package org.kylebeep.legacyconnector.core;

import com.google.common.collect.MapMaker;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import org.kylebeep.legacyconnector.api.internal.InPlaceMods;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A hosted mod's listener that throws while a chunk is read from the disk. The game takes the whole chunk for unreadable then, makes the land there anew and
 * saves it over what was built (an {@code Error} stops the server). The chunk itself was read already when the event comes, so it is used. What the save held
 * beside the game's own data, and some listener may not have got, is written again until the mod saves something else under its name.
 */
public final class ChunkReadGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/SavedData");

    /** By key: what was saved, and what the first save since holds there ({@code asked}: there was one; null: nothing). */
    private static final class Kept {
        private final Tag saved;
        private Tag now;
        private boolean asked;

        private Kept(Tag saved) {
            this.saved = saved;
        }
    }

    private static final Map<ChunkAccess, Map<String, Kept>> KEPT = new MapMaker().weakKeys().makeMap();
    private static final Map<String, AtomicLong> FAILURES = new ConcurrentHashMap<>();
    private static boolean listening;

    private ChunkReadGuard() {}

    /** Posts the event of a chunk that was read. {@code post} is the game's own call. */
    public static void post(ChunkDataEvent.Load event, Runnable post) {
        post(event, post, module -> InPlaceMods.versionOfNamespace(module).isPresent());
    }

    static void post(ChunkDataEvent.Load event, Runnable post, Predicate<String> hosted) {
        Map<String, Kept> before = ofMods(event.getData()); // now: a listener may take its part out before it fails
        try {
            post.run();
        } catch (RuntimeException | LinkageError e) {
            String mod = mod(e, hosted);
            if (mod == null) throw e;
            if (!before.isEmpty()) KEPT.put(event.getChunk(), before);
            listen();
            report(mod, event.getChunk(), e);
        }
    }

    /** The hosted mod whose code threw, or null. Only the frames above the reading of the chunk count: below may stand who asked for the chunk. */
    static String mod(Throwable e, Predicate<String> hosted) {
        int depth = 0;
        for (Throwable t = e; t != null && depth < 16; t = t.getCause(), depth++) {
            for (StackTraceElement frame : t.getStackTrace()) {
                if (frame.getClassName().equals("net.minecraft.world.level.chunk.storage.ChunkSerializer")) break;
                String module = frame.getModuleName();
                if (module != null && hosted.test(module)) return module;
            }
        }
        return org.kylebeep.legacyconnector.v1_20_1.migrate.ModOwners1201.of(e);
    }

    /** What mods saved beside the game's own data: in most chunks nothing, and the rest is not copied. */
    private static Map<String, Kept> ofMods(CompoundTag saved) {
        Map<String, Kept> kept = new HashMap<>();
        for (String key : saved.getAllKeys()) {
            // the capability data is read before any listener is asked (CapsSave1201)
            if (OldChunkFormat.TODAYS.contains(key) || key.equals("ForgeCaps") || key.toLowerCase(java.util.Locale.ROOT).startsWith("legacyconnector")) continue;
            kept.put(key, new Kept(saved.get(key).copy()));
        }
        return kept;
    }

    /** Waits for the first failure: a listener of the saving event makes other mods save chunks the slow way. */
    private static synchronized void listen() {
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ChunkDataEvent.Save e) -> write(e.getChunk(), e.getData()));
    }

    /** After the mods have written theirs: what is as in the first save since the failure is no more than a mod's empty start. */
    static void write(ChunkAccess chunk, CompoundTag data) {
        Map<String, Kept> all = KEPT.get(chunk);
        if (all == null) return;
        synchronized (all) {
            for (Iterator<Map.Entry<String, Kept>> i = all.entrySet().iterator(); i.hasNext();) {
                Map.Entry<String, Kept> entry = i.next();
                Kept kept = entry.getValue();
                Tag now = data.get(entry.getKey());
                if (!kept.asked) {
                    kept.asked = true;
                    kept.now = now == null ? null : now.copy();
                } else if (!Objects.equals(now, kept.now)) {
                    i.remove();
                    continue;
                }
                data.put(entry.getKey(), kept.saved.copy());
            }
        }
    }

    private static void report(String mod, ChunkAccess chunk, Throwable e) {
        long n = FAILURES.computeIfAbsent(mod + ' ' + e.getClass().getName(), k -> new AtomicLong()).incrementAndGet();
        if (n == 1) {
            LOG.error("{} could not read its data of the chunk {}; the chunk is used, and that data is kept (logged once, counted after)", mod, chunk.getPos(), e);
            LegacyProblems.record(LegacyProblems.Kind.NBT_FAILURE, mod, "chunk data", String.valueOf(e));
        } else if (Long.bitCount(n) == 1) {
            LOG.warn("{} could not read its data of {} chunks ({})", mod, n, e.toString());
        }
    }
}
