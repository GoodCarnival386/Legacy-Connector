package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/** The items a legacy container crafted from, as the modern crafting event carries them; a legacy handler of that event gets the container's own grid back. */
public final class CraftedGrid1122 extends SimpleContainer {
    private final InventoryCrafting legacy;

    public CraftedGrid1122(InventoryCrafting legacy) {
        super(legacy.getSizeInventory());
        this.legacy = legacy;
        for (int i = 0; i < legacy.getSizeInventory(); i++) setItem(i, Stacks1122.toModern(legacy.getStackInSlot(i)));
    }

    /**
     * {@code ItemCraftedEvent.craftMatrix} for the inventory of the modern event: never null in 1.12.2, and an {@code InventoryCrafting} for both of the
     * game's own grids (handlers cast it, count its items or look for the container behind it).
     */
    public static IInventory of(AbstractContainerMenu menu, Container crafted) {
        if (crafted instanceof CraftedGrid1122 own) return own.legacy;
        if (crafted instanceof CraftingContainer grid) return new ModernGrid1122(ModernContainer1122.of(menu), grid, grid.getWidth(), grid.getHeight());
        return ModernInventory1122.of(crafted == null ? new SimpleContainer(0) : crafted);
    }
}
