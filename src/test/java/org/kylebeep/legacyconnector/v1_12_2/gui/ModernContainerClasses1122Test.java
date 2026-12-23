package org.kylebeep.legacyconnector.v1_12_2.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerChest;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerMerchant;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.12.2 mod asks {@code player.openContainer instanceof ContainerChest} (or Workbench, Merchant) about the game's own menus (#178). */
class ModernContainerClasses1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void chest() {
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(5, new ItemStack(Items.STICK, 3));
        ChestMenu menu = ChestMenu.threeRows(1, new Inventory(null), chest);
        ContainerChest view = assertInstanceOf(ContainerChest.class, ModernContainer1122.of(menu));
        assertSame(view, ModernContainer1122.of(menu));
        assertEquals(63, view.inventorySlots.size());
        assertEquals(27, view.getLowerChestInventory().getSizeInventory());
        assertEquals(3, view.getLowerChestInventory().getStackInSlot(5).getCount());
        assertSame(view.getLowerChestInventory(), view.inventorySlots.get(5).inventory);
    }

    @Test
    void workbench() {
        CraftingMenu menu = new CraftingMenu(1, new Inventory(null));
        ContainerWorkbench view = assertInstanceOf(ContainerWorkbench.class, ModernContainer1122.of(menu));
        assertEquals(46, view.inventorySlots.size());
        assertEquals(9, view.craftMatrix.getSizeInventory());
        menu.slots.get(3).container.setItem(2, new ItemStack(Items.STICK, 7));
        assertEquals(7, view.craftMatrix.getStackInSlot(2).getCount());
        assertEquals(true, view.craftResult.isEmpty());
    }

    @Test
    void merchant() {
        MerchantMenu menu = new MerchantMenu(1, new Inventory(null));
        ContainerMerchant view = assertInstanceOf(ContainerMerchant.class, ModernContainer1122.of(menu));
        assertEquals(39, view.inventorySlots.size());
        assertEquals(3, view.getMerchantInventory().getSizeInventory());
    }
}
