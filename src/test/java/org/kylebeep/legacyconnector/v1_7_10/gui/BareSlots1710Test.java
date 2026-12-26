package org.kylebeep.legacyconnector.v1_7_10.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10 took a slot without an inventory (a mod's slot that keeps its stack elsewhere): the window with it opens. */
class BareSlots1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static final class Kept extends Slot {
        public int asked;

        public Kept() {
            super(null, 3, 8, 18);
        }

        @Override
        public ItemStack getStack() {
            asked++;
            return null;
        }

        @Override
        public void onSlotChanged() {}

        @Override
        public int getSlotStackLimit() {
            return 1;
        }
    }

    @Test
    void theModernSlotAsksTheModsSlot() {
        var kept = new Kept();
        var slot = new LegacySlot(kept);
        assertEquals(8, slot.x);
        assertTrue(slot.getItem().isEmpty());
        assertEquals(1, kept.asked);
        assertEquals(1, slot.getMaxStackSize());
        slot.setChanged();
    }

    @Test
    void itsContainerIsEmpty() {
        var none = LegacyInventoryContainer.of(null);
        assertNull(none.legacy());
        assertEquals(0, none.getContainerSize());
        assertTrue(none.isEmpty());
        assertTrue(none.getItem(0).isEmpty());
        assertTrue(none.removeItem(0, 1).isEmpty());
        assertEquals(0, none.getSlotsForFace(Direction.UP).length);
        assertFalse(none.canPlaceItem(0, net.minecraft.world.item.ItemStack.EMPTY));
        none.setItem(0, net.minecraft.world.item.ItemStack.EMPTY);
        none.setChanged();
        none.clearContent();
    }
}
