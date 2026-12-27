package org.kylebeep.legacyconnector.compat.kubejs.old;

import net.minecraft.world.item.ItemStack;

/** {@code stack.withChance(0.5)}: KubeJS 2101 leaves chances to each recipe add-on; everything that wants a plain stack takes {@link #item}. */
public record Chanced(ItemStack item, double chance) {
    public String getId() {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
    }

    public int getCount() {
        return item.getCount();
    }

    public boolean hasChance() {
        return true;
    }
}
