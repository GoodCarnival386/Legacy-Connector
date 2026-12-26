package org.kylebeep.legacyconnector.core.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.gui.ModernInventory1122;
import org.kylebeep.legacyconnector.v1_7_10.gui.ModernInventory1710;

/** Old code loops "while something is left" on our answers: none may say "there is room" or "moved" when nothing can be moved (#766). */
class EndlessLoopsTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    private static final class NoRoom extends SimpleContainer {
        NoRoom() {
            super(4);
        }

        @Override
        public int getMaxStackSize() {
            return 0;
        }
    }

    private static final class Locked extends ItemStackHandler {
        Locked() {
            super(3);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 0;
        }
    }

    @Test
    void aModernInventoryWithoutRoomShowsNoSlots() {
        NoRoom none = new NoRoom();
        assertEquals(0, ModernInventory1710.of(none).getSizeInventory());
        assertEquals(0, ModernInventory1122.of(none).getSizeInventory());
        assertEquals(9, ModernInventory1710.of(new SimpleContainer(9)).getSizeInventory());
        assertEquals(9, ModernInventory1122.of(new SimpleContainer(9)).getSizeInventory());
        Locked locked = new Locked();
        assertEquals(0, Slotless.slots(locked));
        locked.setStackInSlot(2, new ItemStack(Items.STICK));
        assertEquals(3, Slotless.slots(locked), "what it holds can still be taken out");
        assertEquals(5, Slotless.slots(new ItemStackHandler(5)));
    }

    /** The insertion loop of the old machines, around the view of such an inventory. */
    @Test
    void theOldInsertionLoopEnds() {
        var inventory = ModernInventory1710.of(new NoRoom());
        int left = 5, rounds = 0;
        while (left > 0) {
            int slot = -1;
            for (int i = 0; i < inventory.getSizeInventory() && slot < 0; i++) if (inventory.getStackInSlot(i) == null) slot = i;
            if (slot < 0) break;
            left -= Math.min(left, inventory.getInventoryStackLimit());
            assertTrue(++rounds < 100, "the loop ends");
        }
        assertEquals(5, left);
    }

    @Test
    void aShiftClickThatMovesNothingIsNotRepeated() {
        SimpleContainer items = new SimpleContainer(2);
        items.setItem(0, new ItemStack(Items.STICK, 5));
        List<Slot> slots = List.of(new Slot(items, 0, 0, 0), new Slot(items, 1, 0, 0));
        assertTrue(QuickMoves.moved(slots, 0, () -> items.getItem(0).copy()).isEmpty());
        // a crafting result: the clicked slot looks the same after the round, another one does not
        ItemStack again = QuickMoves.moved(slots, 0, () -> {
            items.setItem(1, new ItemStack(Items.STICK, items.getItem(1).getCount() + 5));
            return items.getItem(0).copy();
        });
        assertEquals(5, again.getCount());
        assertTrue(QuickMoves.moved(slots, 0, () -> ItemStack.EMPTY).isEmpty());
    }

    private static final class Merging1122 extends legacyconnector.v1_12_2.net.minecraft.inventory.Container {
        Merging1122(int limit) {
            var inventory = new legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic("test", false, 1);
            addSlotToContainer(new legacyconnector.v1_12_2.net.minecraft.inventory.Slot(inventory, 0, 0, 0) {
                @Override
                public int getSlotStackLimit() {
                    return limit;
                }
            });
        }

        boolean merge(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
            return mergeItemStack(stack, 0, 1, false);
        }

        @Override
        public boolean canInteractWith(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
            return true;
        }
    }

    @Test
    void aSlotThatTakesNothingIsNotMergedInto() {
        var stack = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(new ItemStack(Items.STICK, 5));
        assertFalse(new Merging1122(0).merge(stack));
        assertEquals(5, stack.getCount());
        assertTrue(new Merging1122(3).merge(stack));
        assertEquals(2, stack.getCount());
    }

    @Test
    void aTankMadeSmallerThanItsContentsTakesNothing() {
        var fluid = new legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid("loop_test");
        var tank = new legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidTank(new legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack(fluid, 900), 1000);
        tank.setCapacity(500);
        var more = new legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack(fluid, 100);
        assertEquals(0, tank.fill(more, false));
        assertEquals(0, tank.fill(more, true));
        assertEquals(900, tank.getFluidAmount());
        assertEquals(0, tank.drain(-5, true).amount);
        assertEquals(900, tank.drain(5000, true).amount);
        assertNull(tank.getFluid());

        var fluid1122 = new legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid("loop_test", null, null);
        var tank1122 = new legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidTank(fluid1122, 900, 1000);
        tank1122.setCapacity(500);
        var more1122 = new legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack(fluid1122, 100);
        assertEquals(0, tank1122.fill(more1122, false));
        assertEquals(0, tank1122.fill(more1122, true));
        assertEquals(900, tank1122.getFluidAmount());
    }
}
