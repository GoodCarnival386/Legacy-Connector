package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityFallingBlock;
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
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;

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

    /** 1.7.10's constructor sets yOffset to half the height (0.98) and the box at posY - yOffset: a block that falls from y starts at y + 0.01, not in the block above. */
    @Test
    void oneOf1710StartsWhereItsBlockStood() throws ReflectiveOperationException {
        var level = sandInTheAir();
        var modern = FallingBlockEntity.fall(level, AT.above(9), Blocks.SAND.defaultBlockState());
        var world = new legacyconnector.v1_7_10.net.minecraft.world.World(level) {};
        var legacy = (EntityFallingBlock) EntityBridge.construct(modern, () -> new EntityFallingBlock(world, AT.getX() + 0.5D, AT.getY() + 0.5D, AT.getZ() + 0.5D,
                BlockBridge.legacyBlock(Blocks.SAND.defaultBlockState()), 0));
        assertEquals(AT.getY() + 0.01D, modern.getY(), 1.0E-6);
        assertEquals(modern.getY(), modern.yo, 1.0E-6);
        assertEquals(AT, modern.getStartPos());
        assertEquals(AT.getY() + 0.5D, Entity.mcc$get$posY(legacy), 1.0E-6);
        assertEquals(AT.getY() + 0.5D, Entity.mcc$get$prevPosY(legacy), 1.0E-6);
        // the block it takes is the one its middle is in, wherever in it a mod starts it
        modern.setPos(AT.getX() + 0.5D, AT.getY() - 0.19D, AT.getZ() + 0.5D);
        assertTrue(FallingStart.firstTick(modern));
        assertTrue(level.getBlockState(AT).isAir());
        // on a block 7/8 high it lies in the place above, on half a block in the block's own
        modern.setPos(3.5D, 60.875D, 5.5D);
        assertEquals(new BlockPos(3, 61, 5), FallingStart.place(modern, modern.blockPosition()));
        modern.setPos(3.5D, 60.5D, 5.5D);
        assertEquals(new BlockPos(3, 60, 5), FallingStart.place(modern, modern.blockPosition()));
    }

    @Test
    void aViewOf1710HasItsPositionInTheMiddle() throws ReflectiveOperationException {
        var modern = FallingBlockEntity.fall(sandInTheAir(), AT, Blocks.SAND.defaultBlockState());
        var view = new EntityFallingBlock(modern);
        assertEquals(AT.getY() + 0.49D, Entity.mcc$get$posY(view), 1.0E-6);
        assertEquals(AT.getY(), Entity.mcc$get$boundingBox(view).minY, 1.0E-6);
        view.setPosition(1.5D, 80.5D, 2.5D);
        assertEquals(80.01D, modern.getY(), 1.0E-6);
        assertEquals(80.5D, Entity.mcc$get$posY(view), 1.0E-6);
    }

    @Test
    void theModernFallingBlockIsLeftAlone() throws ReflectiveOperationException {
        var level = sandInTheAir();
        var falling = FallingBlockEntity.fall(level, AT, Blocks.SAND.defaultBlockState());
        assertTrue(FallingStart.firstTick(falling));
        assertFalse(falling.isRemoved());
        falling.setPos(3.5D, 60.875D, 5.5D);
        assertEquals(new BlockPos(3, 60, 5), FallingStart.place(falling, falling.blockPosition()));
    }
}
