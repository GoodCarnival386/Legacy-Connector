package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Doors of woods an old version had no door of: its door code answers for them as for its own wooden door. */
class NewDoorsTest {
    private static final BlockPos LOW = new BlockPos(3, 64, 3), UP = LOW.above();

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static BlocksLevel door(Block block) throws ReflectiveOperationException {
        var state = block.defaultBlockState().setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT);
        return BlocksLevel.of(Map.of(LOW, state, UP, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER))).withWorldData().withServer().writable();
    }

    @Test
    void whichDoorsAreNew() {
        assertNull(NewDoors.of(Blocks.OAK_DOOR.defaultBlockState(), 175));
        assertNotNull(NewDoors.of(Blocks.SPRUCE_DOOR.defaultBlockState(), 175));
        assertNull(NewDoors.of(Blocks.SPRUCE_DOOR.defaultBlockState(), 255));
        assertNotNull(NewDoors.of(Blocks.CHERRY_DOOR.defaultBlockState(), 255));
        assertNull(NewDoors.of(Blocks.IRON_DOOR.defaultBlockState(), 175), "no hand opens it");
        assertNull(NewDoors.of(Blocks.STONE.defaultBlockState(), 175));
    }

    @Test
    void metadataAsOfTheWoodenDoor() {
        for (var state : Blocks.SPRUCE_DOOR.getStateDefinition().getPossibleStates()) {
            int own = NewDoors.metadata(state);
            int oak = legacyconnector.v1_12_2.net.minecraft.init.Blocks.SPRUCE_DOOR.getMetaFromState(
                    org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122.toLegacy(state));
            // a half keeps in its metadata only what that half held
            assertEquals(oak, own, state.toString());
        }
    }

    @Test
    void in1710ASpruceDoorOpensAndShuts() throws ReflectiveOperationException {
        var level = door(Blocks.SPRUCE_DOOR);
        var world = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level);
        var there = world.getBlock(3, 65, 3);
        assertTrue(legacyconnector.v1_7_10.net.minecraft.block.BlockDoor.mcc$isWoodenDoor(world, there, 3, 65, 3));
        var door = (legacyconnector.v1_7_10.net.minecraft.block.BlockDoor) legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_door;
        assertFalse(door.func_150015_f(world, 3, 65, 3));
        assertEquals(8 | 16, door.getFullMetadata(world, 3, 65, 3) & ~3);
        door.func_150014_a(world, 3, 65, 3, true);
        assertTrue(level.getBlockState(UP).getValue(DoorBlock.OPEN));
        assertSame(Blocks.SPRUCE_DOOR, level.getBlockState(UP).getBlock());
    }

    @Test
    void in1122ACherryDoorOpens() throws ReflectiveOperationException {
        var level = door(Blocks.CHERRY_DOOR);
        var world = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(level);
        var at = legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(LOW);
        assertFalse(legacyconnector.v1_12_2.net.minecraft.block.BlockDoor.isOpen(world, at));
        ((legacyconnector.v1_12_2.net.minecraft.block.BlockDoor) legacyconnector.v1_12_2.net.minecraft.init.Blocks.OAK_DOOR).toggleDoor(world, at, true);
        assertTrue(level.getBlockState(LOW).getValue(DoorBlock.OPEN));
        assertTrue(legacyconnector.v1_12_2.net.minecraft.block.BlockDoor.isOpen(world, at));
    }
}
