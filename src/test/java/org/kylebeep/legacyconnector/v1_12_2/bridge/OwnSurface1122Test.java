package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        assertTrue(LegacyBiomes1122.ownSurface(biome, null, 7, 1, -2, ground));
        assertEquals(Blocks.MYCELIUM, ground.block(16 + 2, top, -32 + 5));
        assertEquals(Blocks.CLAY, ground.block(16 + 5, top, -32 + 2), "x and z are not swapped");
        assertEquals(Blocks.STONE, ground.block(16 + 2, top - 1, -32 + 5), "the pass left bare stone below");
        assertEquals(Blocks.GRASS_BLOCK, ground.block(16 + 9, top, -32), "another biome's column");
        assertEquals(Blocks.DIRT, ground.block(16 + 9, top - 1, -32));
    }
}
