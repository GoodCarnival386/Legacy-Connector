package org.kylebeep.legacyconnector.v1_7_10.gui;

import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import org.junit.jupiter.api.Test;

/** A container that replaces its slot objects while open (scrolling) is followed by the menu's slots. */
class SlotRebuild1710Test {
    private static final class TestContainer extends Container {
        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    @Test
    void menuSlotFollowsTheReplacedSlot() {
        TestContainer container = new TestContainer();
        InventoryBasic inventory = new InventoryBasic("test", false, 27);
        Slot first = new Slot(inventory, 0, 0, 0);
        container.inventorySlots.add(first);
        LegacySlot menuSlot = new LegacySlot(container, 0, first);
        assertSame(first, menuSlot.legacy());

        container.inventorySlots.clear();
        assertSame(first, menuSlot.legacy(), "an emptied list leaves the slot the menu was made with");
        Slot next = new Slot(inventory, 12, 0, 0);
        container.inventorySlots.add(next);
        assertSame(next, menuSlot.legacy());
    }
}
