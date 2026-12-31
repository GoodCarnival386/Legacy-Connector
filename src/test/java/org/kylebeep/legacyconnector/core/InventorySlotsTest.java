package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_20_1.migrate.InventoryTicks1201;

/** The old games counted the slot of a ticked stack inside its own list: worn armour 0 to 3, the off hand 0. */
class InventorySlotsTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void eachListCountsFromZero() {
        Inventory inv = new Inventory(null);
        assertEquals(0, InventorySlots.inList(inv, 0));
        assertEquals(35, InventorySlots.inList(inv, 35));
        assertEquals(0, InventorySlots.inList(inv, 36));
        assertEquals(2, InventorySlots.inList(inv, 38));
        assertEquals(3, InventorySlots.inList(inv, 39));
        assertEquals(0, InventorySlots.inList(inv, 40));
    }

    @Test
    void onlyAStackTheInventoryHoldsThereIsCountedAnew() {
        Inventory inv = new Inventory(null);
        ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE), shield = new ItemStack(Items.SHIELD);
        inv.armor.set(2, chest);
        inv.offhand.set(0, shield);
        assertEquals(2, InventorySlots.inList(inv, chest, 38));
        assertEquals(38, InventorySlots.inList(inv, new ItemStack(Items.DIRT), 38));
        assertEquals(5, InventorySlots.inList(inv, chest, 5));
        assertEquals(120, InventorySlots.inList(inv, chest, 120));
        assertTrue(InventorySlots.offhand(inv, shield, 40) && InventorySlots.offhand(inv, shield, 0));
        assertFalse(InventorySlots.offhand(inv, chest, 38) || InventorySlots.offhand(inv, chest, 0));
    }

    @Test
    void theGamesOwnItemsKeepTheirSlot() {
        Inventory inv = new Inventory(null);
        assertEquals(38, InventoryTicks1201.listSlot(inv, new ItemStack(Items.IRON_CHESTPLATE), 38));
        assertEquals(3, InventoryTicks1201.listSlot(inv, new ItemStack(Items.IRON_CHESTPLATE), 3));
    }
}
