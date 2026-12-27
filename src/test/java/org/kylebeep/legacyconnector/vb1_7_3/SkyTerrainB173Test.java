package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Random;
import java.util.function.IntFunction;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.BlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.world.LightType;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.Biome;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.source.*;
import legacyconnector.vb1_7_3.net.minecraft.world.chunk.Chunk;
import legacyconnector.vb1_7_3.net.minecraft.world.gen.chunk.SkyChunkGenerator;
import legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.*;
import org.junit.jupiter.api.*;

/**
 * The sky dimension's terrain, its decoration and the features generators place, block for block. The numbers are digests of the blocks and of the
 * random numbers used, taken from the original classes in the same small worlds.
 */
class SkyTerrainB173Test {

    private static final int SIDE = 48;

    /** Blocks of three by three chunks; outside there is air, and what is put there counts in the digest too. */
    private static int at(int x, int y, int z) { return x < 0 || z < 0 || x >= SIDE || z >= SIDE || y < 0 || y >= 128 ? -1 : (x * SIDE + z) * 128 + y; }

    /** Rough ground of the given blocks with holes, for one feature alone. */
    private static void ground(Land land, Random random, int top, int under, int rock) {
        for (int x = 0; x < SIDE; x++) for (int z = 0; z < SIDE; z++) {
            int height = 58 + random.nextInt(3);
            for (int y = 30; y <= height; y++) {
                int id = y == height ? top : y > height - 4 ? under : rock;
                if (random.nextInt(9) == 0) id = 0;
                land.ids[at(x, y, z)] = (short) id;
            }
            if (random.nextInt(12) == 0) for (int y = height; y < 61; y++) land.ids[at(x, y, z)] = 9;
        }
    }

    static class Land extends World {
        short[] ids;
        int outside, x, z;
        long seed;
        private final BiomeSource source = new FixedBiomeSource(Biome.SKY, 0.5, 0);
        Land() { ids = new short[SIDE * SIDE * 128]; }

        int digest() { return Arrays.hashCode(ids) * 31 + outside; }
        private int id(int bx, int by, int bz) { int i = at(bx - x, by, bz - z); return i < 0 ? 0 : ids[i] & 255; }
        private boolean put(int bx, int by, int bz, int id, int meta) {
            int i = at(bx - x, by, bz - z);
            if (i < 0) outside += (bx * 31 + by) * 31 + bz + id * 7919 + meta;
            else ids[i] = (short) (id | meta << 8);
            return true;
        }
        private int top(int bx, int bz, boolean solid) {
            for (int y = 127; y >= 0; y--) { int id = id(bx, y, bz); if (id != 0 && (solid ? Block.BLOCKS[id].material.isSolid() || Block.BLOCKS[id].material.isFluid() : id != 37 && id != 38 && id != 83 && id != 51)) return y + 1; }
            return solid ? -1 : 0;
        }

        @Override public BiomeSource getBiomeSource() { return source; }
        @Override public long getSeed() { return seed; }
        @Override public int getBlockId(int bx, int by, int bz) { return id(bx, by, bz); }
        @Override public boolean isAir(int bx, int by, int bz) { return id(bx, by, bz) == 0; }
        @Override public Material getMaterial(int bx, int by, int bz) { int id = id(bx, by, bz); return id == 0 ? Material.AIR : Block.BLOCKS[id].material; }
        @Override public boolean setBlock(int bx, int by, int bz, int id) { return put(bx, by, bz, id, 0); }
        @Override public boolean setBlockWithoutNotifyingNeighbors(int bx, int by, int bz, int id) { return put(bx, by, bz, id, 0); }
        @Override public boolean setBlockWithoutNotifyingNeighbors(int bx, int by, int bz, int id, int meta) { return put(bx, by, bz, id, meta); }
        @Override public int getTopY(int bx, int bz) { return top(bx, bz, false); }
        @Override public int getTopSolidBlockY(int bx, int bz) { return top(bx, bz, true); }
        @Override public int getBrightness(int bx, int by, int bz) { return 9; }
        @Override public int getBrightness(LightType type, int bx, int by, int bz) { return 9; }
        @Override public boolean hasSkyLight(int bx, int by, int bz) { return true; }
        @Override public BlockEntity getBlockEntity(int bx, int by, int bz) { return null; }
    }

    private static byte[] blocks(Chunk chunk) { return chunk.mcc$blocks(); }

    private static int feature(IntFunction<Feature> make, int top, int under, int rock, int low, int high) {
        int digest = 0;
        for (int seed = 0; seed < 60; seed++) {
            var land = new Land();
            var random = new Random(seed);
            ground(land, random, top, under, rock);
            var feature = make.apply(seed);
            for (int i = 0; i < 40; i++) digest = digest * 31 + (feature.generate(land, random, 8 + random.nextInt(32), low + random.nextInt(high - low), 8 + random.nextInt(32)) ? 1 : 0);
            digest = digest * 31 + land.digest() + random.nextInt(1000);
        }
        return digest;
    }

    private static int terrain(long seed, int x, int z) {
        var land = new Land();
        land.seed = seed;
        var sky = new SkyChunkGenerator(land, seed);
        int digest = 0;
        for (int cx = 0; cx < 8; cx++) for (int cz = 0; cz < 8; cz++) digest = digest * 31 + Arrays.hashCode(blocks(sky.getChunk(x + cx, z + cz)));
        return digest;
    }

    /** Terrain of three by three chunks around the origin of the area, then the decoration of the four that meet in its middle. */
    private static int decorated(long seed, int x, int z) {
        var land = new Land();
        land.seed = seed;
        land.x = x * 16;
        land.z = z * 16;
        var sky = new SkyChunkGenerator(land, seed);
        for (int cx = 0; cx < 3; cx++) for (int cz = 0; cz < 3; cz++) {
            byte[] blocks = blocks(sky.getChunk(x + cx, z + cz));
            for (int bx = 0; bx < 16; bx++) for (int bz = 0; bz < 16; bz++) for (int y = 0; y < 128; y++)
                land.ids[at(cx * 16 + bx, y, cz * 16 + bz)] = (short) (blocks[(bx * 16 + bz) * 128 + y] & 255);
        }
        for (int cx = 0; cx < 2; cx++) for (int cz = 0; cz < 2; cz++) sky.decorate(sky, x + cx, z + cz);
        return land.digest();
    }

    private static boolean[] opaque;

    @BeforeAll static void boot() throws Exception {
        InteractionManagerB173Test.bootstrap();
        VanillaB173.init();
        opaque = Block.BLOCKS_OPAQUE.clone();
        Arrays.fill(Block.BLOCKS_OPAQUE, false);
        for (int id : new int[] {1, 2, 3, 4, 5, 7, 12, 13, 14, 15, 16, 17, 18, 19, 21, 22, 23, 24, 25, 35, 41, 42, 45, 46, 47, 48, 49, 54, 56, 57, 58, 61, 62, 73, 74, 80, 82, 84, 86, 87, 88, 89, 91, 95}) Block.BLOCKS_OPAQUE[id] = true;
    }
    @AfterAll static void restore() { System.arraycopy(opaque, 0, Block.BLOCKS_OPAQUE, 0, opaque.length); }

    @Test void features() {
        Assertions.assertAll(
                () -> assertEquals(1818383715, feature(seed -> new NetherFirePatchFeature(), 87, 87, 87, 50, 64), "fire"),
                () -> assertEquals(2131658173, feature(seed -> new PumpkinPatchFeature(), 2, 3, 1, 50, 64), "pumpkin"),
                () -> assertEquals(-2033883373, feature(seed -> new CactusPatchFeature(), 12, 12, 1, 54, 64), "cactus"),
                () -> assertEquals(-1120123605, feature(seed -> new SugarCanePatchFeature(), 2, 3, 1, 57, 62), "sugar cane"),
                () -> assertEquals(-900455498, feature(seed -> new GrassPatchFeature(31, 1), 2, 3, 1, 50, 90), "grass"),
                () -> assertEquals(706853206, feature(seed -> new DeadBushPatchFeature(32), 12, 12, 1, 50, 90), "dead bush"),
                () -> assertEquals(-563310877, feature(seed -> new SpringFeature(8), 2, 3, 1, 31, 56), "spring"),
                () -> assertEquals(1841401905, feature(seed -> new NetherLavaSpringFeature(10), 87, 87, 87, 31, 60), "lava spring"),
                () -> assertEquals(-946885279, feature(seed -> new GlowstoneClusterRareFeature(), 87, 87, 87, 32, 58), "glowstone"),
                () -> assertEquals(-664928763, feature(seed -> new PineTreeFeature(), 2, 3, 1, 57, 62), "pine"),
                () -> assertEquals(-809060778, feature(seed -> new ClayOreFeature(32), 12, 12, 12, 57, 62), "clay"),
                () -> assertEquals(470572184, feature(seed -> new DungeonFeature(), 2, 3, 1, 31, 58), "dungeon"),
                () -> assertEquals(-572810134, feature(seed -> new OreFeature(16, 16), 2, 3, 1, 20, 60), "ore"));
    }

    @Test void terrain() {
        Assertions.assertAll(
                () -> assertEquals(2129256542, terrain(1L, 0, 0)),
                () -> assertEquals(632344505, terrain(1L, -5, 9)),
                () -> assertEquals(-98294310, terrain(42L, 100, -100)),
                () -> assertEquals(1993018299, terrain(-7741L, 3, 3)),
                () -> assertEquals(-330841291, terrain(-7741L, -60, 40)));
    }

    @Test void decoration() {
        Assertions.assertAll(
                () -> assertEquals(410524087, decorated(1L, 0, 0)),
                () -> assertEquals(-1482899303, decorated(1L, -5, 9)),
                () -> assertEquals(1717691284, decorated(42L, 100, -100)),
                () -> assertEquals(-1752170465, decorated(-7741L, 3, 3)),
                () -> assertEquals(20972565, decorated(-7741L, -60, 40)));
    }
}
