package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod writes into the tile entity of the game's note block is there the next time it asks, and the block plays it. */
class NoteStateTest {
    private static final BlockPos AT = new BlockPos(8, 64, 8);
    private BlocksLevel level;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void empty() throws Exception {
        level = BlocksLevel.of(Map.of(AT, Blocks.NOTE_BLOCK.defaultBlockState())).writable().withServer();
    }

    private int note() {
        return level.getBlockState(AT).getValue(NoteBlock.NOTE);
    }

    @Test
    void theNoteStays1710() {
        class Tile extends legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityNote {
            Tile() {
                super(level, AT);
            }
        }
        var first = new Tile();
        var second = new Tile();
        Tile.mcc$set$note(first, (byte) 12);
        assertEquals(12, note());
        assertEquals(12, Tile.mcc$get$note(second), "each view shows the same block");
        second.changePitch();
        assertEquals(13, Tile.mcc$get$note(first));
        assertFalse(Tile.mcc$get$previousRedstoneState(first));
        Tile.mcc$set$previousRedstoneState(first, true);
        assertTrue(level.getBlockState(AT).getValue(NoteBlock.POWERED));
        Tile.mcc$set$note(first, (byte) 24);
        second.changePitch();
        assertEquals(0, note());
    }

    @Test
    void aTileOfAModsOwnKeepsItsNote1710() {
        var own = new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityNote();
        legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityNote.mcc$set$note(own, (byte) 7);
        assertEquals(7, legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityNote.mcc$get$note(own));
        assertEquals(0, note());
    }

    @Test
    void aPlantPutIntoTheGamesPotIsThere1122() {
        level.put(AT, Blocks.FLOWER_POT.defaultBlockState());
        var world = new legacyconnector.v1_12_2.net.minecraft.world.World(level) {};
        var pos = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(8, 64, 8);
        var tile = (legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFlowerPot) world.getTileEntity(pos);
        var red = legacyconnector.v1_12_2.net.minecraft.init.Blocks.RED_FLOWER;
        tile.setItemStack(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(red, 1, 0));
        assertEquals(Blocks.POTTED_POPPY, level.getBlockState(AT).getBlock());
        tile.setItemStack(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(red, 1, 1));
        assertEquals(Blocks.POTTED_BLUE_ORCHID, level.getBlockState(AT).getBlock());
        tile.setItemStack(legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY);
        assertEquals(Blocks.FLOWER_POT, level.getBlockState(AT).getBlock());
    }

    @Test
    void theNoteStays1122() {
        var world = new legacyconnector.v1_12_2.net.minecraft.world.World(level) {};
        var pos = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(8, 64, 8);
        var tile = (legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityNote) world.getTileEntity(pos);
        legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityNote.mcc$set$note(tile, (byte) 9);
        assertEquals(9, note());
        var again = (legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityNote) world.getTileEntity(pos);
        assertEquals(9, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityNote.mcc$get$note(again));
    }
}
