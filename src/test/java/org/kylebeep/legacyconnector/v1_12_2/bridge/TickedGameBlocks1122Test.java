package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.12.2 mod's growth lamp calls {@code updateTick} on a plant of the game that the shim has no code for: the plant in the world grows. */
class TickedGameBlocks1122Test {
    private static final BlockPos AT = new BlockPos(5, 70, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aChorusFlowerOnEndStoneGrows() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(AT, Blocks.CHORUS_FLOWER.defaultBlockState(), AT.below(), Blocks.END_STONE.defaultBlockState()))
                .withWorldData().withServer().writable();
        var world = WorldBridge1122.wrap((Level) level);
        var pos = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(5, 70, 5);
        var state = world.getBlockState(pos);
        state.getBlock().updateTick(world, pos, state, new Random(1));
        assertTrue(level.getBlockState(AT).is(Blocks.CHORUS_PLANT));
        assertTrue(level.getBlockState(AT.above()).is(Blocks.CHORUS_FLOWER));
    }
}
