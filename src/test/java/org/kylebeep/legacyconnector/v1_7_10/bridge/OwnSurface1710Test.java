package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.NoiseGeneratorPerlin;
import legacyconnector.v1_7_10.net.minecraft.world.gen.NoiseGeneratorSimplex;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.FakeGround;
import testmod1710.Biomes1710;

/** A 1.7.10 biome in a normal world gets the ground its own surface pass makes, and the noise that pass is given is the original's. */
class OwnSurface1710Test {
    private BiomeGenBase[] before;

    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    @BeforeEach
    void keep() {
        before = BiomeGenBase.getBiomeGenArray().clone();
    }

    @AfterEach
    void restore() {
        System.arraycopy(before, 0, BiomeGenBase.getBiomeGenArray(), 0, before.length);
    }

    @Test
    void theBiomesOwnPassMakesTheGround() {
        var biome = new Biomes1710.OwnGround(62);
        assertTrue(LegacyBiomes.hasOwnSurface(biome));
        assertFalse(LegacyBiomes.hasOwnSurface(new Biomes1710.Plain(63)));
        int x = 16 + 3, z = -32 + 4, top = FakeGround.TOP;
        var ground = new FakeGround()
                .put(x, top - 1, z + 1, Blocks.OAK_PLANKS) // a house's floor
                .put(x, top - 2, z + 1, Blocks.AIR); // a cave
        assertNotNull(LegacyBiomes.ownSurface(biome, null, 7, 1, -2, ground));
        assertEquals(Blocks.MYCELIUM, ground.block(x, top, z));
        for (int d = 1; d <= 4; d++) assertEquals(Blocks.CLAY, ground.block(x, top - d, z), "depth " + d);
        assertEquals(Blocks.STONE, ground.block(x, top - 6, z));
        assertEquals(Blocks.STONE, ground.block(x, 1, z), "no bedrock up here");
        assertEquals(Blocks.OAK_PLANKS, ground.block(x, top - 1, z + 1));
        assertEquals(Blocks.AIR, ground.block(x, top - 2, z + 1));
        assertEquals(Blocks.WATER, ground.block(16, 63, -32), "water in the ground");
        assertEquals(Blocks.GRASS_BLOCK, ground.block(16 + 9, top, z), "another biome's column");
    }

    @Test
    void theGroundKeepsTheMetadataTheBiomeChose() {
        var ground = new FakeGround();
        assertNotNull(LegacyBiomes.ownSurface(new Biomes1710.PodzolGround(64), null, 7, 1, -2, ground));
        assertEquals(Blocks.PODZOL, ground.block(16 + 3, FakeGround.TOP, -32 + 4));
        assertEquals(Blocks.DIRT, ground.block(16 + 3, FakeGround.TOP - 1, -32 + 4));
    }

    @Test
    void theNoiseOfAnAreaIsTheOriginals() {
        var random = new Random(5);
        var octaves = new NoiseGeneratorSimplex[4];
        for (int i = 0; i < 4; i++) octaves[i] = new NoiseGeneratorSimplex(random);
        double[] area = new NoiseGeneratorPerlin(new Random(5), 4).func_151599_a(null, 32, -16, 3, 2, 0.0625, 0.0625, 1);
        for (int dz = 0; dz < 2; dz++) {
            for (int dx = 0; dx < 3; dx++) {
                double sum = 0;
                for (int i = 0; i < 4; i++) {
                    double wide = 0.0625 / (1 << i);
                    sum += octaves[i].func_151605_a((32 + dx) * wide + octaves[i].field_151612_b, (-16 + dz) * wide + octaves[i].field_151613_c) * 0.55 * (1 << i);
                }
                assertEquals(sum, area[dz * 3 + dx], 1e-9);
            }
        }
    }

    @Test
    void thePassIsToldThePlacesTheOldGeneratorTold() {
        var biome = new Biomes1710.OwnGround(62);
        LegacyBiomes.ownSurface(biome, null, 7, 1, -2, new FakeGround());
        // the chunk's corner is right, the place inside the chunk is swapped; x runs fastest, and the biome ends at x 8
        assertEquals(8 * 16, biome.asked.size());
        assertEquals(java.util.List.of("16 -32", "16 -31", "16 -30"), biome.asked.subList(0, 3));
        assertEquals("17 -32", biome.asked.get(8));
        assertEquals("31 -25", biome.asked.get(8 * 16 - 1));
    }

    @Test
    void aMountainAboveTheOldHeightIsLeftToTheBiomesFields() {
        var ground = new FakeGround().raise(16 + 3, -32 + 4);
        byte[] done = LegacyBiomes.ownSurface(new Biomes1710.OwnGround(62), null, 7, 1, -2, ground);
        assertFalse(org.kylebeep.legacyconnector.core.worldgen.OwnSurface.has(done, 3, 4));
        assertTrue(org.kylebeep.legacyconnector.core.worldgen.OwnSurface.has(done, 3, 5));
        for (int x = 0; x < 8; x++) for (int z = 0; z < 16; z++) ground.raise(16 + x, -32 + z);
        assertNull(LegacyBiomes.ownSurface(new Biomes1710.OwnGround(62), null, 7, 1, -2, ground), "no column at all");
    }

    @Test
    void everyBiomeOfTheChunkIsFoundOnce() {
        assertEquals(java.util.List.of("moor", "heath"), java.util.List.copyOf(org.kylebeep.legacyconnector.core.worldgen.OwnSurface.kinds(1, -2,
                (x, z) -> z == -32 ? null : x < 16 + 3 ? "moor" : "heath")));
    }
}
