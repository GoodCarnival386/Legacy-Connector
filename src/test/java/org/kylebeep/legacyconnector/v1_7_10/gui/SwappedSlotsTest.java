package org.kylebeep.legacyconnector.v1_7_10.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.gui.ModernContainer1122;

/** The game's creative window swaps its slot list when the inventory tab is shown: a mod that looks for the slot under the mouse must see the slots shown. */
class SwappedSlotsTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Creative extends AbstractContainerMenu {
        final SimpleContainer list = new SimpleContainer(2), inventory = new SimpleContainer(3);

        Creative() {
            super(null, 0);
            list.setItem(0, new ItemStack(Items.STICK));
            inventory.setItem(0, new ItemStack(Items.BUCKET, 2));
            show(list, 18);
        }

        void show(SimpleContainer shown, int y) {
            slots.clear();
            for (int i = 0; i < shown.getContainerSize(); i++) slots.add(new Slot(shown, i, 9 + i * 18, y));
        }

        @Override
        public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(net.minecraft.world.entity.player.Player player) {
            return true;
        }
    }

    @Test
    void theViewOf1710Follows() {
        Creative menu = new Creative();
        var view = ModernContainers1710.of(menu);
        assertEquals(2, view.inventorySlots.size());
        var kept = view.getSlot(0);
        assertSame(kept, ModernContainers1710.of(menu).getSlot(0));
        menu.show(menu.inventory, 54);
        assertSame(view, ModernContainers1710.of(menu));
        assertEquals(3, view.inventorySlots.size());
        assertEquals(3, view.inventoryItemStacks.size());
        assertEquals(54, view.getSlot(0).yDisplayPosition);
        assertEquals(2, view.getSlot(0).getStack().mcc$count());
        menu.show(menu.list, 18);
        assertEquals(2, ModernContainers1710.of(menu).inventorySlots.size());
        assertEquals(18, view.getSlot(1).yDisplayPosition);
    }

    @Test
    void theViewOf1122Follows() {
        Creative menu = new Creative();
        var view = ModernContainer1122.of(menu);
        menu.show(menu.inventory, 54);
        assertSame(view, ModernContainer1122.of(menu));
        assertEquals(3, view.inventorySlots.size());
        assertEquals(54, view.getSlot(0).yPos);
        menu.show(menu.list, 18);
        assertEquals(2, ModernContainer1122.of(menu).inventorySlots.size());
    }

    @Test
    void aSlotAModPutInStays() {
        Creative menu = new Creative();
        var view = ModernContainers1710.of(menu);
        var own = new legacyconnector.v1_7_10.net.minecraft.inventory.Slot(view.getSlot(0).inventory, 0, 1, 1);
        view.inventorySlots.set(0, own);
        assertSame(own, ModernContainers1710.of(menu).getSlot(0));
    }

    /** The other windows never swap: a chest's slots stand where they are drawn, in both views. */
    @Test
    void aChestsSlotsStandWhereTheyAreDrawn() {
        var menu = net.minecraft.world.inventory.ChestMenu.threeRows(3, new net.minecraft.world.entity.player.Inventory(null), new SimpleContainer(27));
        var of1710 = ModernContainers1710.of(menu);
        var of1122 = ModernContainer1122.of(menu);
        assertEquals(63, of1710.inventorySlots.size());
        assertEquals(63, of1122.inventorySlots.size());
        for (Slot shown : menu.slots) {
            assertEquals(shown.x, of1710.getSlot(shown.index).xDisplayPosition);
            assertEquals(shown.y, of1710.getSlot(shown.index).yDisplayPosition);
            assertEquals(shown.x, of1122.getSlot(shown.index).xPos);
            assertEquals(shown.y, of1122.getSlot(shown.index).yPos);
        }
    }
}
