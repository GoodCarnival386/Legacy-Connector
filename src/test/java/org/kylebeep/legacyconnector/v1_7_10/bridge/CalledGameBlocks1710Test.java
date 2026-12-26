package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBeacon;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityCommandBlock;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;

/** A mod places a block of the game, or gives it an event, by calling its hook. */
class CalledGameBlocks1710Test {
    private GridWorld1710 world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void enter() throws ReflectiveOperationException {
        world = Allocated.of(GridWorld1710.class).reset();
    }

    @Test
    void theNoteBlockPlaysTheNoteItIsTold() {
        world.setBlock(0, 64, 0, Blocks.noteblock);
        assertTrue(Blocks.noteblock.onBlockEventReceived(world, 0, 64, 0, 2, 12));
        assertEquals(java.util.List.of("note.snare 3.0", "note 0.50 65.20 0.50"), world.log);
    }

    @Test
    void aRenamedItemNamesTheBlock() {
        var named = new ItemStack(Items.apple).setStackDisplayName("Mine");
        var hopper = new HopperBlockEntity(BlockPos.ZERO, net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState());
        world.setBlock(0, 64, 0, Blocks.hopper);
        world.setTileEntity(0, 64, 0, new TileEntityHopper(hopper));
        Blocks.hopper.onBlockPlacedBy(world, 0, 64, 0, null, null);
        Blocks.hopper.onBlockPlacedBy(world, 0, 64, 0, null, named);
        assertEquals("Mine", hopper.getCustomName().getString());

        var beacon = new BeaconBlockEntity(BlockPos.ZERO, net.minecraft.world.level.block.Blocks.BEACON.defaultBlockState());
        world.setBlock(0, 64, 0, Blocks.beacon);
        world.setTileEntity(0, 64, 0, new TileEntityBeacon(beacon));
        Blocks.beacon.onBlockPlacedBy(world, 0, 64, 0, null, named);
        assertEquals("Mine", beacon.getCustomName().getString());
        assertEquals("Mine", new TileEntityBeacon(beacon).getInventoryName());

        var command = new CommandBlockEntity(BlockPos.ZERO, net.minecraft.world.level.block.Blocks.COMMAND_BLOCK.defaultBlockState());
        world.setBlock(0, 64, 0, Blocks.command_block);
        world.setTileEntity(0, 64, 0, new TileEntityCommandBlock(command));
        Blocks.command_block.onBlockPlacedBy(world, 0, 64, 0, null, named);
        assertEquals("Mine", command.getCommandBlock().getCustomName().getString());
    }
}
