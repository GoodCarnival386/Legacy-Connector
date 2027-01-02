package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.crafting.Ingredient;

/** How many times tags were updated, for the ingredients' caches. On its own: ingredients are made while the game's classes initialise. */
public final class IngredientGeneration {
    private static final AtomicInteger COUNT = new AtomicInteger();

    private IngredientGeneration() {}

    public static int now() {
        return COUNT.get();
    }

    static void next() {
        COUNT.incrementAndGet();
    }

    /** The stacks of an ingredient's values, each kind once: what {@code Ingredient.getItems} computes. */
    public static ItemStack[] stacks(Ingredient.Value[] values) {
        var out = ItemStackLinkedSet.createTypeAndComponentsSet();
        Arrays.stream(values).forEach(v -> out.addAll(v.getItems()));
        return out.toArray(ItemStack[]::new);
    }

    /** Whether the stacks are (or hold) the barrier a tag value answers for a tag with no members ("Empty Tag: ..."). */
    public static boolean emptyTagBarrier(ItemStack[] stacks) {
        if (stacks == null) return false;
        for (ItemStack stack : stacks) {
            if (!stack.is(net.minecraft.world.item.Items.BARRIER)) continue;
            var name = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
            if (name != null && name.getString().startsWith("Empty Tag: ")) return true;
        }
        return false;
    }
}
