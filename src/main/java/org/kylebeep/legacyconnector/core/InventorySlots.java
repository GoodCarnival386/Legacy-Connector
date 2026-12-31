package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The slots a player's inventory ticks its stacks with. 1.21.1 counts on over the whole inventory (armour 36 to 39, off hand 40); every version up to
 * 1.20.6 counted inside each list (armour 0 to 3, off hand 0).
 */
public final class InventorySlots {
    private InventorySlots() {}

    /** The place inside its own list (items, armour, off hand) of the place {@code slot} in the whole inventory. */
    public static int inList(Inventory inventory, int slot) {
        int own = slot - inventory.items.size();
        if (own < 0) return slot;
        return own >= inventory.armor.size() ? own - inventory.armor.size() : own;
    }

    /** {@link #inList(Inventory, int)} for a stack the inventory holds in {@code slot}; any other stack (a bag ticks what it holds) keeps its number. */
    public static int inList(Inventory inventory, ItemStack stack, int slot) {
        return slot >= inventory.items.size() && slot < inventory.getContainerSize() && inventory.getItem(slot) == stack ? inList(inventory, slot) : slot;
    }

    /** Whether {@code stack} lies in the off hand under {@code slot}, a place in the whole inventory or in the off hand's own list. */
    public static boolean offhand(Inventory inventory, ItemStack stack, int slot) {
        int first = inventory.items.size() + inventory.armor.size();
        int own = slot >= first ? slot - first : slot;
        return own >= 0 && own < inventory.offhand.size() && inventory.offhand.get(own) == stack;
    }
}
