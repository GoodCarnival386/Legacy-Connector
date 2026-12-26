package org.kylebeep.legacyconnector.v1_7_10.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** #310: a machine shows its programmed recipe as stacks of size 0; 1.7.10 drew them, the modern screen saw empty slots. */
class GhostStackSlot1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static net.minecraft.world.item.ItemStack drawn(LegacySlot slot) {
        var out = new net.minecraft.world.item.ItemStack[1];
        LegacySlot.showing(() -> out[0] = slot.getItem());
        return out[0];
    }

    @Test
    void aStackOfSizeZeroIsDrawnButCannotBeTaken() {
        InventoryBasic recipe = new InventoryBasic("recipe", false, 1);
        LegacySlot slot = new LegacySlot(new Slot(recipe, 0, 0, 0));
        assertTrue(drawn(slot).isEmpty());
        ItemStack ghost = new ItemStack(Items.diamond, 5, 0).copy();
        ItemStack.mcc$set$stackSize(ghost, 0);
        recipe.setInventorySlotContents(0, ghost);
        assertTrue(slot.getItem().isEmpty(), "for everything but drawing the slot is empty");
        assertSame(net.minecraft.world.item.Items.DIAMOND, drawn(slot).getItem());
        assertEquals(1, drawn(slot).getCount(), "no number");
        assertEquals(0, ItemStack.mcc$get$stackSize(recipe.getStackInSlot(0)), "drawing changes nothing");
    }

    @Test
    void aStackTheGameUsedUpIsNoGhost() {
        var modern = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH);
        ItemStack held = ItemStack.mcc$wrap(modern);
        modern.shrink(1);
        InventoryBasic inventory = new InventoryBasic("player", false, 1);
        inventory.setInventorySlotContents(0, held);
        assertTrue(drawn(new LegacySlot(new Slot(inventory, 0, 0, 0))).isEmpty());
    }
}
