package org.kylepitcock.legacyconnector.compat.mods.chromaticraft;

import java.util.Comparator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ChromatiCraft (1.7.10) compat, keyed by its mod id. Its End overhaul ({@code EndOverhaulManager}) works out every tendril and
 * island of the world seed the first time it decorates an End chunk: about 16 s, under the mod's generation lock. That happened
 * when the first player of a session entered the End, and the arrival froze behind it. Once the server has started this
 * generates the chunk of the End arrival platform in the background, so the mod's own callback does that setup on a generation
 * thread, the normal way, before anyone arrives. A player who enters the End sooner waits only for what is left.
 * {@code -Dlegacyconnector.chromaticraftEndWarmup=false} turns it off. Remove when the mod's End setup no longer costs seconds.
 */
public final class EndOverhaulWarmup {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ChromatiCraft");
    private static final String MOD_ID = "ChromatiCraft";
    /** The chunk holding the End arrival platform (100, 49, 0): generated on the first visit anyway. */
    private static final ChunkPos PLATFORM = new ChunkPos(6, 0);
    /** Keeps the chunk loading while the setup runs; lapses by itself after five minutes. */
    private static final TicketType<ChunkPos> WARMUP =
            TicketType.create("legacyconnector_end_warmup", Comparator.comparingLong(ChunkPos::toLong), 20 * 60 * 5);

    private EndOverhaulWarmup() {}

    public static void install() {
        if ("false".equalsIgnoreCase(org.kylepitcock.legacyconnector.compat.CompatFlags.CHROMATICRAFT_END_WARMUP.get("true"))) return;
        NeoForge.EVENT_BUS.addListener(EndOverhaulWarmup::onServerStarted);
    }

    private static boolean present() {
        try {
            for (var mod : org.kylepitcock.legacyconnector.core.LegacyMods.all()) {
                if (MOD_ID.equalsIgnoreCase(mod.legacyId)) return true;
            }
        } catch (RuntimeException | LinkageError ignored) {
            // no legacy mod list: nothing to warm up
        }
        return false;
    }

    private static void onServerStarted(ServerStartedEvent event) {
        if (!present()) return;
        ServerLevel end = event.getServer().getLevel(Level.END);
        if (end == null) return;
        long start = System.nanoTime();
        end.getChunkSource().addRegionTicket(WARMUP, PLATFORM, 0, PLATFORM);
        // Never ask from the server thread: there getChunkFuture parks the thread until the chunk is done, and a chunk system that
        // processes new tickets on the next server tick (C2ME) then never gets one (a reported start-up deadlock). From another
        // thread the request is queued to the server thread and the event returns at once.
        net.minecraft.Util.backgroundExecutor().execute(() -> end.getChunkSource()
                .getChunkFuture(PLATFORM.x, PLATFORM.z, ChunkStatus.FULL, true).whenComplete((result, error) -> {
                    long ms = (System.nanoTime() - start) / 1_000_000L;
                    if (error != null) LOG.warn("ChromatiCraft End warm-up failed after {} ms", ms, error);
                    else LOG.info("ChromatiCraft End warm-up: platform chunk generated in {} ms", ms);
                }));
    }
}
