package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.OneSided1122;

/** {@code World.mayPlace} as 1.12.2's bytecode has it: the blocks answer themselves. */
class MayPlace1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theBlocksAreAsked() throws ReflectiveOperationException {
        var world = WorldBridge1122.wrap(BlocksLevel.of(Map.of(
                new net.minecraft.core.BlockPos(1, 64, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                new net.minecraft.core.BlockPos(2, 64, 0), net.minecraft.world.level.block.Blocks.REPEATER.defaultBlockState())).withServer());
        var air = new BlockPos(0, 64, 0);
        var stone = new BlockPos(1, 64, 0);
        var repeater = new BlockPos(2, 64, 0);
        var block = new OneSided1122();
        var player = Allocated.of(EntityPlayerMP.class); // for a player the event comes from elsewhere
        assertTrue(world.mayPlace(block, air, true, EnumFacing.UP, player));
        assertFalse(world.mayPlace(block, air, true, EnumFacing.NORTH, player), "not on a wall");
        assertFalse(world.mayPlace(block, stone, true, EnumFacing.UP, player));
        assertFalse(world.mayPlace(Blocks.STONE, repeater, true, EnumFacing.UP, player));
        assertTrue(world.mayPlace(Blocks.ANVIL, repeater, true, EnumFacing.UP, player), "an anvil falls onto redstone parts");
        assertFalse(world.mayPlace(Blocks.ANVIL, stone, true, EnumFacing.UP, player));
    }

    /** A click with the item of a block that says nothing itself takes the game's own way to place, and the block is asked there too. */
    @Test
    void aSaplingGoesOntoGrassAndNotOntoStone() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(
                new net.minecraft.core.BlockPos(0, 63, 0), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(),
                new net.minecraft.core.BlockPos(1, 63, 0), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState())).withServer();
        var item = new legacyconnector.v1_12_2.net.minecraft.item.ItemBlock(new OneSided1122.Sapling());
        var player = Allocated.of(EntityPlayerMP.class);
        var world = WorldBridge1122.wrap(level);
        assertFalse(item.canPlaceBlockOnSide(world, new BlockPos(0, 63, 0), EnumFacing.UP, player, null), "on stone");
        assertTrue(item.canPlaceBlockOnSide(world, new BlockPos(1, 63, 0), EnumFacing.UP, player, null), "on grass");
        assertFalse(org.kylebeep.legacyconnector.v1_12_2.adapter.BlockItemsForTests.agrees(item, level, new net.minecraft.core.BlockPos(0, 64, 0)));
        assertTrue(org.kylebeep.legacyconnector.v1_12_2.adapter.BlockItemsForTests.agrees(item, level, new net.minecraft.core.BlockPos(1, 64, 0)));
    }
}
