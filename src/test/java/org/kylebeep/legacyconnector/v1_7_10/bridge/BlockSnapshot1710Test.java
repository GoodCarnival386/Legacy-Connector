package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.BlockSnapshot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;

/** Forge 1.7.10's snapshot of a block: restoring it here or elsewhere, and saving it with its tile entity's data. */
class BlockSnapshot1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Made without a constructor. */
    static class Grid extends GridWorld1710 {
        @Override public void markBlockForUpdate(int x, int y, int z) { }
    }

    @Test
    void anotherBlockIsOnlyReplacedByForce() throws ReflectiveOperationException {
        var world = Allocated.of(Grid.class).reset();
        world.setBlock(20, 5, 40, Blocks.stone, 0, 3);
        var snapshot = BlockSnapshot.getBlockSnapshot(world, 20, 5, 40);
        assertTrue(snapshot.restore(), "nothing changed");
        world.setBlock(20, 5, 40, Blocks.gold_block, 0, 3);
        assertFalse(snapshot.restore());
        assertSame(Blocks.gold_block, world.getBlock(20, 5, 40));
        assertTrue(snapshot.restoreToLocation(world, 21, 5, 40, true, false));
        assertSame(Blocks.stone, world.getBlock(21, 5, 40));
        assertSame(Blocks.gold_block, world.getBlock(20, 5, 40));
    }

    @Test
    void aRejectedWriteDoesNotRestoreTileData() throws ReflectiveOperationException {
        var world = Allocated.of(Grid.class).reset();
        var target = Allocated.of(RejectingGrid.class).reset();
        var tile = new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity();
        target.setTileEntity(21, 5, 40, tile);
        var data = new NBTTagCompound();
        data.setInteger("x", 20);
        var snapshot = new BlockSnapshot(world, 20, 5, 40, Blocks.furnace, 2, data);
        assertFalse(snapshot.restoreToLocation(target, 21, 5, 40, true, false));
        assertEquals(21, tile.xCoord);
    }

    static class RejectingGrid extends Grid {
        @Override
        public boolean setBlock(int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.block.Block block, int meta, int flags) {
            return false;
        }
    }

    @Test
    void movingTileDataKeepsTheDestinationCoordinates() throws ReflectiveOperationException {
        var world = Allocated.of(Grid.class).reset();
        world.setBlock(20, 5, 40, Blocks.furnace, 2, 3);
        world.setBlock(21, 6, 41, Blocks.furnace, 2, 3);
        var source = new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity();
        var target = new legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity();
        world.setTileEntity(20, 5, 40, source);
        world.setTileEntity(21, 6, 41, target);
        var snapshot = BlockSnapshot.getBlockSnapshot(world, 20, 5, 40);
        assertTrue(snapshot.restoreToLocation(world, 21, 6, 41, false, false));
        assertEquals(21, target.xCoord);
        assertEquals(6, target.yCoord);
        assertEquals(41, target.zCoord);
        assertEquals(20, snapshot.nbt.getInteger("x"));
    }

    @Test
    void itIsSavedAndReadAgain() throws ReflectiveOperationException {
        var data = new NBTTagCompound();
        data.setInteger("burning", 7);
        var tag = new NBTTagCompound();
        new BlockSnapshot(Allocated.of(Grid.class).reset(), 20, 5, 40, Blocks.furnace, 2, data).writeToNBT(tag);
        var read = BlockSnapshot.readFromNBT(tag);
        assertSame(Blocks.furnace, read.getReplacedBlock());
        assertEquals(2, read.meta);
        assertEquals(7, read.nbt.getInteger("burning"));
        assertEquals(read, BlockSnapshot.readFromNBT(tag));
        assertEquals(read.hashCode(), BlockSnapshot.readFromNBT(tag).hashCode());
    }
}
