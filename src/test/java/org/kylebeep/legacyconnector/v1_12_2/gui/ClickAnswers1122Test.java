package org.kylebeep.legacyconnector.v1_12_2.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_12_2.net.minecraft.inventory.Slot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.TestComponents;

/** 1.12.2, {@code Container.slotClick}: a click and a shift-click answer what lay in the slot, every other kind of click nothing. */
class ClickAnswers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        TestComponents.bindLegacyMeta();
    }

    /** Two slots, three apples in the first. */
    public static class Box extends Container {
        final Slot full;

        public Box() {
            var inventory = new InventoryBasic("box", false, 2);
            inventory.setInventorySlotContents(0, new ItemStack(Items.APPLE, 3));
            full = addSlotToContainer(new Slot(inventory, 0, 0, 0));
            addSlotToContainer(new Slot(inventory, 1, 18, 0));
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    @Test
    void aClickAnswersACopyOfWhatLayThere() {
        var box = new Box();
        ItemStack answer = box.slotClick(0, 0, ClickType.PICKUP, null);
        assertEquals(3, answer.getCount());
        assertNotSame(box.full.getStack(), answer);
        assertTrue(box.slotClick(1, 1, ClickType.PICKUP, null).isEmpty());
        assertTrue(box.slotClick(-999, 0, ClickType.PICKUP, null).isEmpty());
    }

    @Test
    void theOtherClicksAnswerNothing() {
        var box = new Box();
        assertTrue(box.slotClick(0, 0, ClickType.QUICK_MOVE, null).isEmpty()); // no player's menu here: nothing moved
        assertTrue(box.slotClick(0, 0, ClickType.SWAP, null).isEmpty());
        assertTrue(box.slotClick(0, 2, ClickType.PICKUP, null).isEmpty()); // the middle button is a click of its own kind
    }
}
