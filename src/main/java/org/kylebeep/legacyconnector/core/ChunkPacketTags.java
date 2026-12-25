package org.kylebeep.legacyconnector.core;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * The block entity data in a chunk packet, for mods written for 1.13.2 to 1.17.1: the client put the chunk into its level first and then handed each block entity
 * its data ({@code ClientPacketListener.handleLevelChunk}). Since 1.18 the data is read before the chunk is there, and a block entity that asks the level for its own
 * block meanwhile gets {@code void_air}: found with a mod that reads a property of that state, which cost the player the whole chunk. Their data waits for the
 * chunk here. (Hosted 1.7.10 and 1.12.2 block entities wait on their own.)
 */
public final class ChunkPacketTags {
    private ChunkPacketTags() {}

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/ChunkTags");
    private static final Set<Class<?>> FAILED = ConcurrentHashMap.newKeySet();
    /** What waits for the chunk whose packet this thread reads. */
    private static final ThreadLocal<Queue<Runnable>> WAITING = new ThreadLocal<>();

    private static final ClassValue<Boolean> CHUNK_FIRST = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return chunkFirst(LegacyCallers.writtenFor(type));
        }
    };

    /** Whether the game of this version ({@code null}: not a translated mod) had the chunk in the level first. */
    static boolean chunkFirst(String version) {
        if (version == null) return false;
        for (String v : new String[] {"1.13", "1.14", "1.15", "1.16", "1.17"}) if (version.startsWith(v)) return true;
        return false;
    }

    /** Runs {@code packet}, which puts the chunk into the level, then hands over the data that waited for it. */
    public static void around(Runnable packet) {
        Queue<Runnable> before = WAITING.get();
        Queue<Runnable> mine = new ArrayDeque<>();
        WAITING.set(mine);
        try {
            packet.run();
        } finally {
            if (before == null) WAITING.remove();
            else WAITING.set(before);
        }
        for (Runnable read; (read = mine.poll()) != null; ) read.run();
    }

    /** A block entity of the packet's chunk is to read its data. */
    public static void read(BlockEntity blockEntity, Runnable read) {
        read(blockEntity, CHUNK_FIRST::get, () -> !blockEntity.isRemoved(), read);
    }

    static void read(Object blockEntity, Predicate<Class<?>> waits, java.util.function.BooleanSupplier there, Runnable read) {
        Queue<Runnable> waiting = WAITING.get();
        Class<?> type = blockEntity.getClass();
        if (waiting == null || !waits.test(type)) {
            read.run();
            return;
        }
        waiting.add(() -> {
            if (!there.getAsBoolean()) return;
            try {
                read.run();
            } catch (RuntimeException | LinkageError e) {
                // the others still get theirs
                if (FAILED.add(type)) LOG.error("{} failed to read its data from a chunk packet (reported once)", type.getName(), e);
            }
        });
    }
}
