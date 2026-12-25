package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The surface pass of a legacy biome ({@code genTerrainBlocks}) in the modern overworld. The old generators gave it columns of bare stone, water and air and
 * it put its ground there; the modern chunk has its ground already. So the pass gets a bare copy of the chunk ({@link #bare}), and what it changed there is
 * put into the chunk ({@link #write}) where the game's own natural ground, water or air is: not into buildings, ores or caves.
 */
public final class OwnSurface {
    public static final byte AIR = 0, WATER = 1, STONE = 2;
    /** The old generators' height. */
    public static final int HEIGHT = 256;
    /** At and below this y the passes put bedrock, which the modern world has further down. */
    private static final int BEDROCK = 5;
    /** How deep soil the pass left as stone is taken off. */
    private static final int SOIL_DEPTH = 8;

    private static final Set<Block> SOIL = Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.SAND, Blocks.RED_SAND,
            Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD, Blocks.SNOW_BLOCK);
    private static final Set<Block> ROCK = Set.of(Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.TUFF);

    private OwnSurface() {}

    /** The chunk the pass is for; coordinates are the world's. */
    public interface Ground {
        /** The first y above ground and water. */
        int surface(int x, int z);

        /** The first y above the ground, under water. */
        int floor(int x, int z);

        /** Whether the column is in the biome. */
        boolean mine(int x, int z);

        BlockState get(int x, int y, int z);

        void set(int x, int y, int z, BlockState state);
    }

    /** What the pass left at a place of the chunk (0 to 15): null for what it was given. */
    public interface Result {
        BlockState at(int dx, int y, int dz);
    }

    public static Ground of(WorldGenLevel level, Predicate<BlockPos> mine) {
        var pos = new BlockPos.MutableBlockPos();
        return new Ground() {
            @Override
            public int surface(int x, int z) {
                return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            }

            @Override
            public int floor(int x, int z) {
                return Math.min(surface(x, z), level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
            }

            @Override
            public boolean mine(int x, int z) {
                return mine.test(pos.set(x, surface(x, z) - 1, z));
            }

            @Override
            public BlockState get(int x, int y, int z) {
                return level.getBlockState(pos.set(x, y, z));
            }

            @Override
            public void set(int x, int y, int z, BlockState state) {
                level.setBlock(pos.set(x, y, z), state, 2);
            }
        };
    }

    /** The kinds the chunk's columns answer, each once, in the old generators' order; null for a column without one. */
    public static <B> Set<B> kinds(int chunkX, int chunkZ, java.util.function.BiFunction<Integer, Integer, B> column) {
        Set<B> out = new java.util.LinkedHashSet<>();
        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                B kind = column.apply((chunkX << 4) + dx, (chunkZ << 4) + dz);
                if (kind != null) out.add(kind);
            }
        }
        return out;
    }

    /** The index of a place in {@link #bare}'s array, which is 1.7.10's too. */
    public static int index(int dx, int y, int dz) {
        return (dx << 4 | dz) << 8 | y;
    }

    /** The biome's columns of the chunk as the old generators had them before the surface pass; null when it has none. Other columns are air. */
    public static byte[] bare(Ground ground, int chunkX, int chunkZ) {
        byte[] out = null;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = (chunkX << 4) + dx, z = (chunkZ << 4) + dz;
                int surface = ground.surface(x, z), floor = ground.floor(x, z);
                // a mountain above the old height has no surface the pass could find
                if (surface >= HEIGHT || floor <= BEDROCK + 1 || !ground.mine(x, z)) continue;
                if (out == null) out = new byte[16 * 16 * HEIGHT];
                for (int y = 0; y < surface; y++) out[index(dx, y, dz)] = y < floor ? STONE : WATER;
            }
        }
        return out;
    }

    /** Whether {@link #bare} has the column. */
    public static boolean has(byte[] bare, int dx, int dz) {
        return bare[index(dx, 0, dz)] == STONE;
    }

    /** Puts what the pass made of the bare columns into the chunk. */
    public static void write(Ground ground, int chunkX, int chunkZ, byte[] bare, Result result) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                if (has(bare, dx, dz)) column(ground, (chunkX << 4) + dx, (chunkZ << 4) + dz, dx, dz, bare, result);
            }
        }
    }

    private static void column(Ground ground, int x, int z, int dx, int dz, byte[] bare, Result result) {
        int floor = ground.floor(x, z);
        boolean soil = true;
        for (int y = HEIGHT - 1; y > BEDROCK; y--) {
            BlockState made = result.at(dx, y, dz);
            byte was = bare[index(dx, y, dz)];
            boolean top = was == STONE && soil && floor - y <= SOIL_DEPTH;
            if (made == null && !top) continue;
            BlockState now = ground.get(x, y, z);
            if (was == STONE) {
                soil &= SOIL.contains(now.getBlock());
                if (made == null) {
                    // the pass left bare stone where the modern biome has soil
                    if (soil) ground.set(x, y, z, Blocks.STONE.defaultBlockState());
                } else if (made != now && (SOIL.contains(now.getBlock()) || ROCK.contains(now.getBlock()))) {
                    ground.set(x, y, z, made);
                }
            } else if (was == WATER ? now.is(Blocks.WATER) : now.isAir()) {
                ground.set(x, y, z, made);
            }
        }
    }
}
