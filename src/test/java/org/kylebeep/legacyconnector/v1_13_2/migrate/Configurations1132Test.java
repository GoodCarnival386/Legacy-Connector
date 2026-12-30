package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_17_1.world.NoiseCountFactorDecoratorConfiguration1171;

/** The configurations a 1.13.2 biome is made with, in the forms 1.14 changed. */
class Configurations1132Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void aBlockThatPassesTheTestIsReplaced() {
        var target = World1132.replaceBlock(s -> s.is(Blocks.STONE), Blocks.EMERALD_ORE.defaultBlockState()).targetStates.get(0);
        assertSame(Blocks.EMERALD_ORE.defaultBlockState(), target.state);
        assertTrue(target.target.test(Blocks.STONE.defaultBlockState(), RandomSource.create(1)));
        assertFalse(target.target.test(Blocks.DIRT.defaultBlockState(), RandomSource.create(1)));
    }

    @Test
    void aVillageIsTheOneOfItsBiome() {
        assertEquals("village/plains/town_centers", VillageType1132.pool(VillageType1132.OAK));
        assertEquals("village/desert/town_centers", VillageType1132.pool(VillageType1132.SANDSTONE));
        assertSame(VillageType1132.SPRUCE, VillageType1132.func_202603_a(3));
        assertSame(VillageType1132.OAK, VillageType1132.func_202603_a(9));
    }

    @Test
    void plantsOnTheSeaFloorByNoise() {
        var c = new NoiseCountFactorDecoratorConfiguration1171(120, 80.0D);
        assertEquals(0.0D, c.noiseOffset);
        assertSame(Heightmap.Types.OCEAN_FLOOR_WG, c.heightmap);
    }
}
