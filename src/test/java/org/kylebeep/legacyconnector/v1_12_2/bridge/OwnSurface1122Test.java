package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.FakeGround;
import testmod1122.Biomes1122;

/** A 1.12.2 biome in a normal world gets the ground its own surface pass makes. */
class OwnSurface1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theBiomesOwnPassMakesTheGround() {
        var biome = new Biomes1122.OwnGround();
        assertTrue(LegacyBiomes1122.hasOwnSurface(biome));
        assertFalse(LegacyBiomes1122.hasOwnSurface(new Biomes1122.Plain(0.8F, 0.4F)));
        int top = FakeGround.TOP;
        var ground = new FakeGround();
        assertNotNull(LegacyBiomes1122.ownSurface(biome, null, 7, 1, -2, ground));
        assertEquals(Blocks.MYCELIUM, ground.block(16 + 2, top, -32 + 5));
        assertEquals(Blocks.CLAY, ground.block(16 + 5, top, -32 + 2), "x and z are not swapped");
        assertEquals(Blocks.STONE, ground.block(16 + 2, top - 1, -32 + 5), "the pass left bare stone below");
        assertEquals(Blocks.GRASS_BLOCK, ground.block(16 + 9, top, -32), "another biome's column");
        assertEquals(Blocks.DIRT, ground.block(16 + 9, top - 1, -32));
    }

    @Test
    void thePassIsToldThePlacesTheOldGeneratorTold() {
        var biome = new Biomes1122.OwnGround();
        LegacyBiomes1122.ownSurface(biome, null, 7, 1, -2, new FakeGround());
        // the chunk's corner is right, the place inside the chunk is swapped; x runs fastest, and the biome ends at x 8
        assertEquals(8 * 16, biome.asked.size());
        assertEquals(java.util.List.of("16 -32", "16 -31", "16 -30"), biome.asked.subList(0, 3));
        assertEquals("17 -32", biome.asked.get(8));
        assertEquals("31 -25", biome.asked.get(8 * 16 - 1));
    }

    @Test
    void aMountainAboveTheOldHeightIsLeftToTheBiomesFields() {
        var ground = new FakeGround().raise(16 + 3, -32 + 4);
        byte[] done = LegacyBiomes1122.ownSurface(new Biomes1122.OwnGround(), null, 7, 1, -2, ground);
        assertFalse(org.kylebeep.legacyconnector.core.worldgen.OwnSurface.has(done, 3, 4));
        assertTrue(org.kylebeep.legacyconnector.core.worldgen.OwnSurface.has(done, 3, 5));
        for (int x = 0; x < 8; x++) for (int z = 0; z < 16; z++) ground.raise(16 + x, -32 + z);
        assertNull(LegacyBiomes1122.ownSurface(new Biomes1122.OwnGround(), null, 7, 1, -2, ground), "no column at all");
    }
}
