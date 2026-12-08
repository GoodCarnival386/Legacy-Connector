package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * What a legacy populator reads past the chunks its generation region covers. 1.7.10 generated the chunk a read touched; a modern region
 * holds only half-made chunks out there, which read as air. Generators decide by what they read: Roguelike Dungeons places a room only when
 * its shell is solid and writes many walls only where there is no air, so far rooms and whole floors were left out (#124). In order: a block
 * the layer still has to place there, the block of a chunk that is fully loaded, the block of a chunk another worker has already filled
 * with terrain (status NOISE or later), else the terrain the chunk generator will produce there (its base column: rock, water and air,
 * without surface rules and carvers).
 *
 * <p>Base columns are the expensive part (a full noise evaluation per column: a quarter of the generation time of a pack whose CoFH
 * features test far blocks), so they are shared by all generation threads of a level in a lock-free direct-mapped table; a column is
 * immutable once made, so two threads computing the same one only waste the second copy.
 */
public final class GenerationFarReads {
    /** Column slots per level (a power of two): 16384 columns, 64 chunks' worth. */
    private static final int SLOTS = 1 << 14;

    private record Column(long key, NoiseColumn column) {}

    /** Per level; weak so a stopped server's levels are not kept. */
    private static final Map<ServerLevel, AtomicReferenceArray<Column>> TABLES = new WeakHashMap<>();

    /** The table this thread used last (a thread generates one level at a time); the level weakly, pool threads outlive servers. */
    private static final ThreadLocal<Object[]> LAST = ThreadLocal.withInitial(() -> new Object[] {new java.lang.ref.WeakReference<>(null), null});

    private GenerationFarReads() {
    }

    @SuppressWarnings("unchecked")
    private static AtomicReferenceArray<Column> table(ServerLevel level) {
        Object[] last = LAST.get();
        if (((java.lang.ref.WeakReference<?>) last[0]).get() == level) return (AtomicReferenceArray<Column>) last[1];
        AtomicReferenceArray<Column> table;
        synchronized (TABLES) {
            table = TABLES.computeIfAbsent(level, l -> new AtomicReferenceArray<>(SLOTS));
        }
        last[0] = new java.lang.ref.WeakReference<>(level);
        last[1] = table;
        return table;
    }

    private static int slot(long key) {
        return (int) ((key * 0x9E3779B97F4A7C15L) >>> 50) & (SLOTS - 1);
    }

    public static BlockState state(WorldGenRegion region, BlockPos pos) {
        ServerLevel level = region.getLevel();
        if (level.isOutsideBuildHeight(pos.getY())) return Blocks.AIR.defaultBlockState();
        BlockState pending = DeferredGenWrites.pendingState(level, pos);
        if (pending != null) return pending;
        try {
            var holder = level.getChunkSource().chunkMap.getVisibleChunkIfPresent(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
            if (holder != null) {
                var chunk = holder.getChunkIfPresent(ChunkStatus.FULL);
                if (chunk != null) return chunk.getBlockState(pos);
                // a chunk past NOISE holds the real terrain (and, past SURFACE, its top blocks); reading it costs nothing
                ChunkAccess proto = holder.getChunkIfPresentUnchecked(ChunkStatus.NOISE);
                if (proto != null && proto.getPersistedStatus().isOrAfter(ChunkStatus.NOISE)) return proto.getBlockState(pos);
            }
            AtomicReferenceArray<Column> table = table(level);
            long key = ((long) pos.getX() << 32) | (pos.getZ() & 0xFFFFFFFFL);
            int slot = slot(key);
            Column column = table.get(slot);
            if (column == null || column.key != key) {
                column = new Column(key, level.getChunkSource().getGenerator().getBaseColumn(pos.getX(), pos.getZ(), level,
                        level.getChunkSource().randomState()));
                table.set(slot, column);
            }
            BlockState state = column.column.getBlock(pos.getY());
            return state == null ? Blocks.AIR.defaultBlockState() : state;
        } catch (RuntimeException e) {
            // a chunk generator that cannot predict a column
            return Blocks.AIR.defaultBlockState();
        }
    }
}
