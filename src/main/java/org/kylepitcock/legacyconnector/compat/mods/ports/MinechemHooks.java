package org.kylepitcock.legacyconnector.compat.mods.ports;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** MOD-SPECIFIC: runtime side of the MineChem fixes ({@code loader/.../compat/ports/MinechemFixes}). */
public final class MinechemHooks {
    private MinechemHooks() {}

    /**
     * SynthesisRecipe.add: a recipe without a single ingredient is not registered (1.7.10 registered book, bookshelf and map with empty
     * inputs, which made those items from energy alone). Returns what {@code Map.put} returns.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object putSynthesis(Map map, Object key, Object recipe) {
        if (recipe != null && isEmpty(recipe)) return null;
        return map.put(key, recipe);
    }

    private static boolean isEmpty(Object recipe) {
        try {
            if (Reflect.get(recipe, "shapedRecipe") instanceof Object[] shaped) {
                for (Object o : shaped) if (o != null) return false;
            }
            return !(Reflect.get(recipe, "unshapedRecipe") instanceof Collection<?> unshaped) || unshaped.isEmpty();
        } catch (IllegalStateException e) {
            return false; // another version of the class: keep the recipe
        }
    }

    /** DecomposerBlock.addStacksDroppedOnBlockBreak: the decomposer's output buffer drops too (it was lost). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void decomposerBuffer(Object tile, ArrayList drops) {
        if (tile == null || drops == null) return;
        Object buffer;
        try {
            buffer = Reflect.get(tile, "outputBuffer");
        } catch (IllegalStateException e) {
            return;
        }
        if (!(buffer instanceof Collection<?> stacks)) return;
        for (Object o : stacks) if (o instanceof ItemStack s && ItemStack.mcc$get$stackSize(s) > 0) drops.add(s);
        stacks.clear();
    }

    /** PolytoolContainer.onContainerClosed: the item left in the infusion slot goes back to the player (it was deleted). */
    public static void polytoolClosed(Object container, EntityPlayer player) {
        if (!(container instanceof Container c) || c.inventorySlots.isEmpty() || !(c.inventorySlots.get(0) instanceof Slot slot)) return;
        PortHooks.returnSlot(slot.inventory, player, 0);
    }
}
