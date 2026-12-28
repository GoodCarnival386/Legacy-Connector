package org.kylebeep.legacyconnector.core.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * One old biome map's answers for the game's horizontal searches (128 strongholds of a new or loaded world, each over 225 x 225 blocks). An old
 * layer stack answers a whole area in one call for little more than one of the 16 x 16 pieces its cache asks for. The positions must stay what the
 * single columns give (they are worked out again at every load, and the strongholds of an existing world stand there), so every search compares a
 * piece of the area with them; a map whose two answers differ, or whose areas cost more than the columns, keeps the columns.
 */
public final class BiomeSearchAreas {
    /** The biomes of {@code w * h} blocks from (x, z), x first; null when the map cannot answer. Runs under the map's own locks. */
    @FunctionalInterface
    public interface Map<T> {
        T[] blocks(int x, int z, int w, int h);
    }

    @FunctionalInterface
    public interface Column<T> {
        T at(int x, int z);
    }

    /** Quarts per side of the piece that is compared. */
    static final int PIECE = 8;
    /** Searches that only collect times before they decide. */
    private static final int TRIALS = 4;

    private boolean differs;
    private int searches;
    private long areaNanos, columnNanos;

    /** Whether an area of this map may still be asked for; {@code false} for one smaller than a few pieces. */
    public synchronized boolean worth(int quartRadius) {
        return quartRadius >= PIECE && !differs && (searches < TRIALS || areaNanos <= columnNanos);
    }

    public synchronized boolean differs() {
        return differs;
    }

    /** The biomes at the middle of each quart of the square from (qx, qz), {@code side} quarts wide, x first; null: ask the columns. */
    public <T> T[] quarts(int qx, int qz, int side, Map<T> map, Column<T> column) {
        long start = System.nanoTime();
        int at = (side - PIECE) / 2;
        Object[] piece = new Object[PIECE * PIECE];
        for (int z = 0; z < PIECE; z++) {
            for (int x = 0; x < PIECE; x++) piece[z * PIECE + x] = column.at(middle(qx + at + x), middle(qz + at + z));
        }
        long between = System.nanoTime();
        int w = (side - 1) * 4 + 1;
        T[] blocks = map.blocks(middle(qx), middle(qz), w, w);
        if (blocks == null || blocks.length < w * w) return refuse();
        T[] out = java.util.Arrays.copyOf(blocks, side * side);
        for (int z = 0; z < side; z++) for (int x = 0; x < side; x++) out[z * side + x] = blocks[z * 4 * w + x * 4];
        for (int z = 0; z < PIECE; z++) {
            for (int x = 0; x < PIECE; x++) if (piece[z * PIECE + x] != out[(at + z) * side + at + x]) return refuse();
        }
        long end = System.nanoTime();
        synchronized (this) {
            searches++;
            columnNanos += (between - start) * side * side / (PIECE * PIECE);
            areaNanos += end - start;
        }
        return out;
    }

    private synchronized <T> T[] refuse() {
        differs = true;
        return null;
    }

    private static int middle(int quart) {
        return QuartPos.toBlock(quart) + 2;
    }

    /** The answers of one area as a biome source, for the game's own search to run on. */
    public static BiomeSource source(int qx, int qz, int side, Holder<Biome>[] quarts) {
        return new BiomeSource() {
            @Override
            protected MapCodec<? extends BiomeSource> codec() {
                throw new UnsupportedOperationException();
            }

            @Override
            protected Stream<Holder<Biome>> collectPossibleBiomes() {
                return Stream.of(quarts).distinct();
            }

            @Override
            public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
                return quarts[(z - qz) * side + x - qx];
            }
        };
    }
}
