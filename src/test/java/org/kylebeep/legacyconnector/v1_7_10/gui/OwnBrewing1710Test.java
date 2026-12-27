package org.kylebeep.legacyconnector.v1_7_10.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.ContainerBrewingStand;
import legacyconnector.v1_7_10.net.minecraft.inventory.ICrafting;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBrewingStand;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The container of a mod's own brewing stand: what its slots take, where a shift click goes and the brewing time it sends. */
class OwnBrewing1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Own extends TileEntityBrewingStand {
        @Override
        public void markDirty() {
        }
    }

    private final Own stand = new Own();
    private final InventoryPlayer player = new InventoryPlayer(null);
    private final ContainerBrewingStand container = new ContainerBrewingStand(player, stand);

    private Slot slot(int index) {
        return (Slot) container.inventorySlots.get(index);
    }

    @Test
    void theSlotsTakeWhatBelongsThere() {
        for (int i = 0; i < 3; i++) {
            assertTrue(slot(i).isItemValid(new ItemStack(Items.potionitem)));
            assertTrue(slot(i).isItemValid(new ItemStack(Items.glass_bottle)));
            assertFalse(slot(i).isItemValid(new ItemStack(Items.nether_wart)));
            assertEquals(1, slot(i).getSlotStackLimit());
        }
        assertTrue(slot(3).isItemValid(new ItemStack(Items.nether_wart)));
        assertFalse(slot(3).isItemValid(new ItemStack(Items.diamond)));
        assertFalse(slot(3).isItemValid(null));
    }

    @Test
    void aShiftClickGoesToTheRightSlot() {
        player.setInventorySlotContents(0, new ItemStack(Items.nether_wart)); // the hotbar's first slot is the container's slot 31
        container.transferStackInSlot(null, 31);
        assertEquals(Items.nether_wart, stand.getStackInSlot(3).getItem());
        player.setInventorySlotContents(0, new ItemStack(Items.potionitem));
        container.transferStackInSlot(null, 31);
        assertEquals(Items.potionitem, stand.getStackInSlot(0).getItem());
        player.setInventorySlotContents(0, new ItemStack(Items.diamond));
        container.transferStackInSlot(null, 31);
        assertNull(stand.getStackInSlot(1), "a diamond stays with the player");
        assertEquals(Items.diamond, player.getStackInSlot(9).getItem());
    }

    @Test
    void theBrewingTimeIsSentWhenItChanges() {
        List<Integer> sent = new ArrayList<>();
        stand.setBrewTime(400);
        container.addCraftingToCrafters(new ICrafting() {
            @Override
            public void sendContainerAndContentsToPlayer(Container c, List items) {
            }

            @Override
            public void sendSlotContents(Container c, int slot, ItemStack stack) {
            }

            @Override
            public void sendProgressBarUpdate(Container c, int id, int value) {
                assertEquals(0, id);
                sent.add(value);
            }
        });
        sent.clear();
        container.detectAndSendChanges();
        assertEquals(List.of(), sent);
        stand.setBrewTime(399);
        container.detectAndSendChanges();
        assertEquals(List.of(399), sent);
        container.updateProgressBar(0, 12);
        assertEquals(12, stand.getBrewTime());
    }
}
