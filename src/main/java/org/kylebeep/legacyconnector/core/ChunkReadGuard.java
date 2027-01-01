package org.kylebeep.legacyconnector.core;

import com.google.common.collect.MapMaker;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import org.kylebeep.legacyconnector.api.internal.InPlaceMods;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;
import org.kylebeep.legacyconnector.v1_20_1.migrate.EventBuses1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ModOwners1201;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A hosted mod's listener that throws while a chunk is read from the disk. The game, like Minecraft 1.20.1 before it, takes the whole chunk for unreadable
 * then, makes the land there anew and saves it over what was built (an {@code Error} stops the server). The chunk itself was read already when the event
 * comes, so it is used, and the listeners after the one that threw are asked all the same. Up to 1.12.2 the exception stopped the server, and the save stayed
 * as it was; hosted, such a mod would start empty and write that over its data.
 *
 * <p>So what mods had saved in the chunk is written again in place of what the mod that failed writes, until that mod has something new there. The old data
 * is set aside under {@link #ASIDE} then and stays in the save. A key another mod writes is that mod's, which has read its data: nothing is kept of it.
 */
public final class ChunkReadGuard {
    /** A hosted version's event of a chunk that is read, or written. */
    public interface Reads {}

    public interface Writes {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/SavedData");
    static final String ASIDE = "legacyconnector:unread_chunk_data";

    /** What was saved, and what the failed mod wrote in the first save since ({@code asked}: there was one; null: nothing). */
    private static final class Kept {
        private final Tag saved;
        private Tag now;
        private boolean asked;

        private Kept(Tag saved) {
            this.saved = saved;
        }
    }

    private static final class OfChunk {
        private final Set<String> failed = new HashSet<>();
        private final Map<String, Kept> kept = new HashMap<>();
        private CompoundTag aside;
    }

    private record Reading(ChunkAccess chunk, Map<String, Tag> saved) {}

    private static final class Saving {
        private final OfChunk chunk;
        private final CompoundTag root;
        private final Set<String> written = new HashSet<>();
        private Map<String, Tag> seen;
        private String mod;

        private Saving(OfChunk chunk, CompoundTag root) {
            this.chunk = chunk;
            this.root = root;
            this.seen = ofMods(root);
        }
    }

    private static final Map<ChunkAccess, OfChunk> KEPT = new MapMaker().weakKeys().makeMap();
    private static final Map<String, AtomicLong> FAILURES = new ConcurrentHashMap<>();
    /** Whose a key is, as far as the saves of kept chunks told. */
    private static final Map<String, String> OWNERS = new ConcurrentHashMap<>();
    /** The mod of a listener that threw: the JVM leaves the stack out of an exception it has thrown often. */
    private static final Map<String, String> THREW = new ConcurrentHashMap<>();
    private static final ThreadLocal<Reading> READING = new ThreadLocal<>();
    private static final ThreadLocal<Saving> SAVING = new ThreadLocal<>();
    private static volatile boolean listening;

    private ChunkReadGuard() {}

    /** Posts the event of a chunk that was read, as the bus does. */
    public static void post(IEventBus bus, ChunkDataEvent.Load event) {
        post(bus, event, module -> InPlaceMods.versionOfNamespace(module).isPresent());
    }

    static void post(IEventBus bus, ChunkDataEvent.Load event, Predicate<String> hosted) {
        CompoundTag data = event.getData();
        if (data.get(ASIDE) instanceof CompoundTag aside && !aside.isEmpty()) {
            KEPT.computeIfAbsent(event.getChunk(), k -> new OfChunk()).aside = aside.copy();
            listen();
        }
        Map<String, Tag> saved = ofMods(data);
        saved.replaceAll((key, tag) -> tag.copy()); // now: a listener may take its part out, or change it, before it fails
        Reading before = READING.get();
        READING.set(new Reading(event.getChunk(), saved));
        try {
            EventBuses1201.post(bus, event, (listener, e) -> {
                try {
                    listener.invoke(e);
                } catch (Throwable t) {
                    String mod = mod(t, hosted);
                    if (mod != null) THREW.put(listener.toString(), mod);
                    else if (t.getStackTrace().length == 0) mod = THREW.get(listener.toString());
                    if (mod == null || !failed(mod, t)) throw t;
                }
            });
        } finally {
            if (before == null) READING.remove();
            else READING.set(before);
        }
    }

    /** The hosted mod whose code threw, or null. Only the frames above the listener's call count: below may stand who asked for the chunk. */
    static String mod(Throwable e, Predicate<String> hosted) {
        int depth = 0;
        for (Throwable t = e; t != null && depth < 16; t = t.getCause(), depth++) {
            for (StackTraceElement frame : t.getStackTrace()) {
                if (frame.getClassName().equals(ChunkReadGuard.class.getName())) break;
                String module = frame.getModuleName();
                if (module != null && hosted.test(module)) return module;
                String mod = ModOwners1201.of(frame);
                if (mod != null) return mod;
            }
        }
        return null;
    }

    /** A listener of {@code mod} threw in the event of the chunk this thread is reading. False: there is none, or the JVM itself is in trouble. */
    public static boolean failed(String mod, Throwable e) {
        Reading reading = READING.get();
        if (reading == null || e instanceof VirtualMachineError && !(e instanceof StackOverflowError)) return false;
        OfChunk chunk = KEPT.computeIfAbsent(reading.chunk, k -> new OfChunk());
        synchronized (chunk) {
            chunk.failed.add(mod);
            reading.saved.forEach((key, tag) -> chunk.kept.putIfAbsent(key, new Kept(tag)));
        }
        listen();
        report(mod, reading.chunk, e);
        return true;
    }

    /** What mods saved beside the game's own data: in most chunks nothing. What is in {@code Level} is named {@code Level/<key>}. */
    private static Map<String, Tag> ofMods(CompoundTag root) {
        Map<String, Tag> out = new HashMap<>();
        for (String key : root.getAllKeys()) {
            // the capability data is read before any listener is asked (CapsSave1201)
            if (OldChunkFormat.TODAYS.contains(key) || key.equals("ForgeCaps") || key.toLowerCase(java.util.Locale.ROOT).startsWith("legacyconnector")) continue;
            Tag value = root.get(key);
            if (key.equals(ChunkLevelTag.LEVEL) && value instanceof CompoundTag level) {
                for (String inner : level.getAllKeys()) if (!ChunkLevelTag.isOurs(inner)) out.put(key + '/' + inner, level.get(inner));
            } else {
                out.put(key, value);
            }
        }
        return out;
    }

    private static void put(CompoundTag root, String key, Tag value) {
        String inLevel = ChunkLevelTag.LEVEL + '/';
        if (!key.startsWith(inLevel)) {
            root.put(key, value);
            return;
        }
        CompoundTag level = root.getCompound(ChunkLevelTag.LEVEL);
        level.put(key.substring(inLevel.length()), value);
        root.put(ChunkLevelTag.LEVEL, level);
    }

    /** Waits for the first failure: a listener of the saving event makes other mods save chunks the slow way. */
    private static void listen() {
        if (listening) return;
        synchronized (ChunkReadGuard.class) {
            if (listening) return;
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ChunkReadGuard::begin);
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ChunkReadGuard::end);
            listening = true;
        }
    }

    static void begin(ChunkDataEvent.Save event) {
        ChunkAccess chunk = event.getChunk() instanceof ImposterProtoChunk p ? p.getWrapped() : event.getChunk();
        OfChunk kept = KEPT.get(chunk);
        if (kept == null) SAVING.remove(); // also one whose event broke off
        else SAVING.set(new Saving(kept, event.getData()));
    }

    /** From {@code ChunkDataEvent.getData()}: what is written from now on is the caller's. */
    public static void asked(ChunkDataEvent event) {
        if (!listening || !(event instanceof ChunkDataEvent.Save) || SAVING.get() == null) return;
        String caller = StackWalker.getInstance().walk(frames -> frames.map(StackWalker.StackFrame::toStackTraceElement)
                .filter(f -> !f.getClassName().startsWith("net.neoforged.") && !f.getClassName().startsWith("org.kylebeep.")).map(ChunkReadGuard::module).findFirst().orElse(null));
        turn(caller);
    }

    private static String module(StackTraceElement frame) {
        String module = frame.getModuleName();
        return module != null ? module : frame.getClassName();
    }

    /** In the saving event of a chunk: what is written from now on is {@code mod}'s. */
    public static void turn(String mod) {
        if (!listening) return;
        Saving saving = SAVING.get();
        if (saving == null) return;
        settle(saving);
        saving.mod = mod;
    }

    private static void settle(Saving saving) {
        Map<String, Tag> now = ofMods(saving.root);
        synchronized (saving.chunk) {
            now.forEach((key, value) -> {
                if (value != saving.seen.get(key)) wrote(saving, key, value);
            });
        }
        saving.seen = now;
    }

    private static void wrote(Saving saving, String key, Tag value) {
        OfChunk chunk = saving.chunk;
        if (saving.mod != null) OWNERS.put(key, saving.mod);
        Kept kept = chunk.kept.get(key);
        if (kept == null) return;
        saving.written.add(key);
        if (saving.mod == null || !chunk.failed.contains(saving.mod)) chunk.kept.remove(key);
        else if (!kept.asked) {
            kept.asked = true;
            kept.now = value.copy();
        } else if (!value.equals(kept.now)) {
            aside(chunk, key, kept.saved);
            chunk.kept.remove(key);
        }
    }

    private static void aside(OfChunk chunk, String key, Tag saved) {
        if (chunk.aside == null) chunk.aside = new CompoundTag();
        String name = key;
        for (int i = 2; chunk.aside.contains(name); i++) name = key + '~' + i;
        chunk.aside.put(name, saved);
    }

    /** After the mods have written theirs. */
    static void end(ChunkDataEvent.Save event) {
        Saving saving = SAVING.get();
        SAVING.remove();
        if (saving == null || saving.root != event.getData()) return;
        settle(saving);
        OfChunk chunk = saving.chunk;
        synchronized (chunk) {
            for (Iterator<Map.Entry<String, Kept>> i = chunk.kept.entrySet().iterator(); i.hasNext();) {
                Map.Entry<String, Kept> entry = i.next();
                Kept kept = entry.getValue();
                if (!saving.written.contains(entry.getKey())) {
                    String owner = OWNERS.get(entry.getKey());
                    if (owner != null && !chunk.failed.contains(owner)) { // it read its data, and has none here any more
                        i.remove();
                        continue;
                    }
                    if (kept.asked && kept.now != null) {
                        aside(chunk, entry.getKey(), kept.saved);
                        i.remove();
                        continue;
                    }
                    kept.asked = true;
                }
                put(saving.root, entry.getKey(), kept.saved.copy());
            }
            if (chunk.aside != null) saving.root.put(ASIDE, chunk.aside.copy());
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
