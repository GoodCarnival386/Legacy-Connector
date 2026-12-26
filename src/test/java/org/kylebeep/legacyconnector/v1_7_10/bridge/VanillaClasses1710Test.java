package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.BlockAir;
import legacyconnector.v1_7_10.net.minecraft.block.BlockBrewingStand;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10's air and brewing stand are blocks of their own classes too (Block.registerBlocks). */
class VanillaClasses1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anEmptyPlaceIsABlockAir() throws ReflectiveOperationException {
        assertInstanceOf(BlockAir.class, Blocks.air);
        var world = World.mcc$wrap(BlocksLevel.of(Map.of(new BlockPos(0, 64, 0), net.minecraft.world.level.block.Blocks.BREWING_STAND.defaultBlockState())).withServer());
        assertInstanceOf(BlockAir.class, world.getBlock(0, 65, 0));
        assertTrue(world.isAirBlock(0, 65, 0));
        assertInstanceOf(BlockBrewingStand.class, world.getBlock(0, 64, 0));
    }
}
