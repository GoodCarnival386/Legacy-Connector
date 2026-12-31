package org.kylebeep.legacyconnector.api.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.ISidedInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.12.2 tile that is an inventory and offers no item handler: the hopper of 1.12.2 used the inventory itself (TileEntityHopper.pullItems). */
class OldInventories1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** Two slots; only bread goes into the first. */
    public static class Table extends TileEntity implements IInventory {
        final InventoryBasic held = new InventoryBasic("table", false, 2);

        @Override public int getSizeInventory() { return held.getSizeInventory(); }
        @Override public boolean isEmpty() { return held.isEmpty(); }
        @Override public ItemStack getStackInSlot(int index) { return held.getStackInSlot(index); }
        @Override public ItemStack decrStackSize(int index, int count) { return held.decrStackSize(index, count); }
        @Override public ItemStack removeStackFromSlot(int index) { return held.removeStackFromSlot(index); }
        @Override public void setInventorySlotContents(int index, ItemStack stack) { held.setInventorySlotContents(index, stack); }
        @Override public int getInventoryStackLimit() { return 16; }
        @Override public void markDirty() {}
        @Override public boolean isUsableByPlayer(EntityPlayer player) { return true; }
        @Override public void openInventory(EntityPlayer player) {}
        @Override public void closeInventory(EntityPlayer player) {}
        @Override public boolean isItemValidForSlot(int index, ItemStack stack) { return index == 1 || org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(stack).is(Items.BREAD); }
        @Override public int getField(int id) { return 0; }
        @Override public void setField(int id, int value) {}
        @Override public int getFieldCount() { return 0; }
        @Override public void clear() { held.clear(); }
        @Override public String getName() { return "table"; }
        @Override public boolean hasCustomName() { return false; }
        @Override public legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent getDisplayName() { return held.getDisplayName(); }
    }

    /** In from above, out from below. */
    public static class Oven extends Table implements ISidedInventory {
        @Override public int[] getSlotsForFace(EnumFacing side) { return new int[] {side == EnumFacing.DOWN ? 1 : 0}; }
        @Override public boolean canInsertItem(int index, ItemStack stack, EnumFacing direction) { return direction == EnumFacing.UP; }
        @Override public boolean canExtractItem(int index, ItemStack stack, EnumFacing direction) { return direction == EnumFacing.DOWN; }
    }

    private static net.minecraft.world.item.ItemStack bread(int count) {
        return new net.minecraft.world.item.ItemStack(Items.BREAD, count);
    }

    @Test
    void anInventoryTakesItemsByItsOwnRules() {
        Table table = new Table();
        var items = BuiltinAdapters.items1122(table, Direction.UP, null);
        assertNotNull(items);
        assertEquals(2, items.getSlots());
        assertEquals(4, items.insertItem(0, bread(20), false).getCount(), "the inventory holds 16");
        assertEquals(16, table.getStackInSlot(0).getCount());
        assertEquals(3, items.insertItem(0, new net.minecraft.world.item.ItemStack(Items.APPLE, 3), false).getCount(), "not in this slot");
        assertEquals(5, items.extractItem(0, 5, false).getCount());
        assertEquals(11, table.getStackInSlot(0).getCount());
        assertNotNull(BuiltinAdapters.items1122(table, null, null));
    }

    @Test
    void aSidedOneAlsoByItsSides() {
        Oven oven = new Oven();
        var above = BuiltinAdapters.items1122(oven, Direction.UP, null);
        assertEquals(1, above.getSlots());
        assertTrue(above.insertItem(0, bread(2), false).isEmpty());
        assertEquals(2, oven.getStackInSlot(0).getCount());
        assertTrue(above.extractItem(0, 1, false).isEmpty(), "nothing comes out above");
        assertEquals(2, BuiltinAdapters.items1122(oven, Direction.NORTH, null).insertItem(0, bread(2), false).getCount(), "nothing goes in at the side");
        oven.setInventorySlotContents(1, org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(bread(1)));
        assertEquals(1, BuiltinAdapters.items1122(oven, Direction.DOWN, null).extractItem(0, 1, false).getCount());
    }

    @Test
    void aTileWithoutItemsHasNone() {
        assertNull(BuiltinAdapters.items1122(new TileEntity() {}, Direction.UP, null));
    }
}
