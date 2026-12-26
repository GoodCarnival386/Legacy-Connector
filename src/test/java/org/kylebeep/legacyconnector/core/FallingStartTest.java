package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 and before: a falling block stands until the first tick of its entity, which ends when another block stands there by then. */
class FallingStartTest {
    private static final BlockPos AT = new BlockPos(3, 70, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    private static BlocksLevel sandInTheAir() throws ReflectiveOperationException {
        return BlocksLevel.of(Map.of(AT, Blocks.SAND.defaultBlockState())).withWorldData().withServer().writable();
    }

    private static void firstTicks(BlocksLevel level, FallingBlockEntity falling, Block then, boolean goesOn) {
        assertSame(Blocks.SAND, level.getBlockState(AT).getBlock(), "the block stands until the entity ticks");
        assertEquals(AT, falling.blockPosition());
        if (then != null) level.put(AT, then.defaultBlockState());
        assertEquals(goesOn, FallingStart.firstTick(falling));
        assertEquals(!goesOn, falling.isRemoved());
        assertSame(goesOn ? Blocks.AIR : then, level.getBlockState(AT).getBlock());
        level.put(AT, Blocks.STONE.defaultBlockState());
        if (goesOn) assertTrue(FallingStart.firstTick(falling), "only its first tick looks at the block");
    }

    private static FallingBlockEntity tick1122(BlocksLevel level) {
        var world = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(level);
        var pos = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(AT.getX(), AT.getY(), AT.getZ());
        new legacyconnector.v1_12_2.net.minecraft.block.BlockFalling().updateTick(world, pos, world.getBlockState(pos), new Random(0));
        return (FallingBlockEntity) level.added.getLast();
    }

    @Test
    void aBlockOf1122FallsWhenItStillStands() throws ReflectiveOperationException {
        var level = sandInTheAir();
        firstTicks(level, tick1122(level), null, true);
    }

    @Test
    void aBlockOf1122ThatBecameAnotherOneDoesNotFall() throws ReflectiveOperationException {
        var level = sandInTheAir();
        firstTicks(level, tick1122(level), Blocks.MYCELIUM, false);
    }

    @Test
    void anEntityWithATimeOfItsOwnLeavesTheBlock() throws ReflectiveOperationException {
        var level = sandInTheAir();
        var falling = tick1122(level);
        falling.time = 1;
        level.put(AT, Blocks.STONE.defaultBlockState());
        assertTrue(FallingStart.firstTick(falling));
        assertFalse(falling.isRemoved());
        assertSame(Blocks.STONE, level.getBlockState(AT).getBlock());
    }

    @Test
    void theModernFallingBlockIsLeftAlone() throws ReflectiveOperationException {
        var level = sandInTheAir();
        var falling = FallingBlockEntity.fall(level, AT, Blocks.SAND.defaultBlockState());
        assertTrue(FallingStart.firstTick(falling));
        assertFalse(falling.isRemoved());
    }
}
