package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSnow;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.Cold1122;

/** What a mod's snow and panes inherit from 1.12.2's. */
class OwnSnowAndPane1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void snowLiesOnSolidGroundOnly() throws ReflectiveOperationException {
        var world = WorldBridge1122.wrap(BlocksLevel.of(Map.of(
                new net.minecraft.core.BlockPos(0, 64, 0), Blocks.STONE.defaultBlockState(),
                new net.minecraft.core.BlockPos(1, 64, 0), Blocks.ICE.defaultBlockState())).withServer());
        var snow = new Cold1122.Snow();
        assertTrue(snow.canPlaceBlockAt(world, new BlockPos(0, 65, 0)));
        assertFalse(snow.canPlaceBlockAt(world, new BlockPos(1, 65, 0)), "ice");
        assertFalse(snow.canPlaceBlockAt(world, new BlockPos(2, 65, 0)), "air");
    }

    @Test
    void snowGivesOneMoreThanItsLayers() {
        var snow = new Cold1122.Snow();
        assertEquals(4, snow.quantityDropped(snow.getDefaultState().withProperty(BlockSnow.LAYERS, 3), 0, new Random()));
    }

    @Test
    void silkTouchTakesAPane() {
        var pane = new Cold1122.Pane();
        assertTrue(pane.canSilkHarvest(null, new BlockPos(0, 64, 0), pane.getDefaultState(), null));
    }
}
