package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.MapGenCaves;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The 1.7.10 cave carver: Forge's two hooks, the biome's own surface, and where a cave lies. */
class Carvers1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        PopulationEvents1710Test.bootstrap();
    }

    private static class Caves extends MapGenCaves {
        final BiomeGenBase biome;
        final List<int[]> dug = new ArrayList<>();

        Caves(BiomeGenBase biome) {
            this.biome = biome;
        }

        @Override
        public BiomeGenBase mcc$biomeAt(int x, int z, int chunkX, int chunkZ) {
            return biome;
        }

        @Override
        public void digBlock(Block[] data, int index, int x, int y, int z, int chunkX, int chunkZ, boolean foundTop) {
            dug.add(new int[] {index, x, y, z});
            super.digBlock(data, index, x, y, z, chunkX, chunkZ, foundTop);
        }

        /** One round room in the middle of chunk 0, 0. */
        void room(Block[] blocks, double y) {
            func_151541_a(7L, 0, 0, blocks, 8, y, 8, 5, 0, 0, -1, -1, 1.0D);
        }
    }

    private static Block[] full(Block block) {
        Block[] all = new Block[65536];
        Arrays.fill(all, block);
        return all;
    }

    @Test
    void aCaveIsDugOneBlockAboveTheHeightItIsTestedAt() {
        var caves = new Caves(BiomeGenBase.plains);
        Block[] blocks = full(Blocks.stone);
        caves.room(blocks, 60);
        assertFalse(caves.dug.isEmpty(), "the hook is asked for every block");
        for (int[] d : caves.dug) {
            assertEquals((d[1] * 16 + d[3]) * 256 + d[2] + 1, d[0]);
            assertNull(blocks[d[0]]);
        }
        assertEquals(caves.dug.size(), Arrays.stream(blocks).filter(b -> b == null).count());
    }

    @Test
    void lavaBelowTen() {
        var caves = new Caves(BiomeGenBase.plains);
        Block[] blocks = full(Blocks.stone);
        caves.room(blocks, 10);
        for (int[] d : caves.dug) assertSame(d[2] < 10 ? Blocks.lava : null, blocks[d[0]]);
    }

    @Test
    void theBiomesOwnGroundIsDugAndItsSurfacePutBack() {
        var biome = new BiomeGenBase(210, false) {};
        biome.topBlock = Blocks.netherrack;
        biome.fillerBlock = Blocks.end_stone;
        var caves = new Caves(biome);
        Block[] blocks = full(Blocks.end_stone);
        for (int column = 0; column < 256; column++) for (int y = 60; y < 256; y++) blocks[column * 256 + y] = Blocks.netherrack;
        caves.room(blocks, 60);
        int centre = (8 * 16 + 8) * 256;
        assertNull(blocks[centre + 60]);
        int floor = 60;
        while (blocks[centre + floor] == null) floor--;
        assertSame(Blocks.netherrack, blocks[centre + floor], "the floor of a cave open to the surface");
        assertSame(Blocks.end_stone, blocks[centre + floor - 1]);

        var other = new Caves(BiomeGenBase.plains);
        Block[] untouched = full(Blocks.end_stone);
        other.room(untouched, 60);
        assertTrue(Arrays.stream(untouched).allMatch(b -> b == Blocks.end_stone), "not the ground of this biome");
    }

    @Test
    void waterStopsACaveAsTheHookSays() {
        Block[] blocks = full(Blocks.water); // a room that is stopped is tried again a block further on
        var caves = new Caves(BiomeGenBase.plains);
        caves.room(blocks, 60);
        assertTrue(caves.dug.isEmpty());
        var through = new Caves(BiomeGenBase.plains) {
            @Override
            public boolean isOceanBlock(Block[] data, int index, int x, int y, int z, int chunkX, int chunkZ) {
                return false;
            }
        };
        through.room(blocks, 60);
        assertFalse(through.dug.isEmpty());
    }

    @Test
    void logarithmsRoundDown() {
        assertEquals(2, MathHelper.calculateLogBaseTwo(4));
        assertEquals(2, MathHelper.calculateLogBaseTwo(5));
        assertEquals(2, MathHelper.calculateLogBaseTwo(7));
        assertEquals(3, MathHelper.calculateLogBaseTwo(8));
        assertEquals(-1, MathHelper.calculateLogBaseTwo(0));
    }
}
