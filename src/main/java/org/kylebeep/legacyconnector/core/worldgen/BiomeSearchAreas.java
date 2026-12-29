package org.kylebeep.legacyconnector.core.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.function.LongSupplier;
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
 * piece of the area with them; a map whose two answers differ, or whose areas cost more than the columns, keeps the columns. So does one that cannot
 * answer that much at once (layers that write into an array of a fixed size).
 *
 * <p>A map that works out every block by itself (noise, no layers) gains nothing from an area, but its cache asks for 16 x 16 blocks to answer the 16
 * a search wants of them. Such a map is asked for these blocks one by one.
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
    /** Searches of each way that only collect times before they decide. */
    private static final int TRIALS = 4;

    /** One way to ask: its searches and their time, the comparison included. */
    private static final class Way {
        boolean differs;
        int searches;
        long nanos;

        boolean tried() {
            return searches >= TRIALS;
        }

        long each() {
            return nanos / searches;
        }
    }

    private final Way area = new Way(), points = new Way();
    private int searches;
    private long columnNanos;
    private final LongSupplier clock;

    public BiomeSearchAreas() {
        this(System::nanoTime);
    }

    /** With a clock of the caller's (tests: a pause of a busy machine must not decide). */
    BiomeSearchAreas(LongSupplier clock) {
        this.clock = clock;
    }

    /** The way of the next search; null: the columns. The points are only tried where the area does not pay. */
    private Way next() {
        if (!area.differs && !area.tried()) return area;
        long columns = searches == 0 ? Long.MAX_VALUE : columnNanos / searches;
        boolean pays = !area.differs && area.each() <= columns;
        if (pays && area.each() <= columns / 4) return area;
        if (!points.differs && !points.tried()) return points;
        if (!points.differs && points.each() <= columns && !(pays && area.each() <= points.each())) return points;
        return pays ? area : null;
    }

    /** Whether this map may be asked for more than a column at a time; {@code false} for a search smaller than a few pieces. */
    public synchronized boolean worth(int quartRadius) {
        return quartRadius >= PIECE && next() != null;
    }

    /** The biomes at the middle of each quart of the square from (qx, qz), {@code side} quarts wide, x first; null: ask the columns. */
    public <T> T[] quarts(int qx, int qz, int side, Map<T> map, Column<T> column) {
        Way way;
        synchronized (this) {
            way = next();
        }
        if (way == null) return null;
        long start = clock.getAsLong();
        int at = (side - PIECE) / 2;
        Object[] piece = new Object[PIECE * PIECE];
        for (int z = 0; z < PIECE; z++) {
            for (int x = 0; x < PIECE; x++) piece[z * PIECE + x] = column.at(middle(qx + at + x), middle(qz + at + z));
        }
        long between = clock.getAsLong();
        T[] out;
        try {
            out = way == area ? area(qx, qz, side, map) : points(qx, qz, side, map);
        } catch (RuntimeException | LinkageError e) {
            out = null; // asked once, not in each of the searches
        }
        boolean same = out != null;
        for (int i = 0; same && i < piece.length; i++) same = piece[i] == out[(at + i / PIECE) * side + at + i % PIECE];
        long end = clock.getAsLong();
        synchronized (this) {
            if (!same) {
                way.differs = true;
                return null;
            }
            searches++;
            columnNanos += (between - start) * side * side / (PIECE * PIECE);
            way.searches++;
            way.nanos += end - start;
        }
        return out;
    }

    private static <T> T[] area(int qx, int qz, int side, Map<T> map) {
        int w = (side - 1) * 4 + 1;
        T[] blocks = map.blocks(middle(qx), middle(qz), w, w);
        if (blocks == null || blocks.length < w * w) return null;
        T[] out = java.util.Arrays.copyOf(blocks, side * side);
        for (int z = 0; z < side; z++) for (int x = 0; x < side; x++) out[z * side + x] = blocks[z * 4 * w + x * 4];
        return out;
    }

    private static <T> T[] points(int qx, int qz, int side, Map<T> map) {
        T[] out = null;
        for (int i = 0; i < side * side; i++) {
            T[] one = map.blocks(middle(qx + i % side), middle(qz + i / side), 1, 1);
            if (one == null || one.length == 0) return null;
            if (out == null) out = java.util.Arrays.copyOf(one, side * side);
            out[i] = one[0];
        }
        return out;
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
