package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Damage of a stack as 1.20.1 kept it (unclamped), for the crafting remainders of translated mods (loader {@code RemainderDamage1201}). */
public final class RemainderDamage1201 {
    private RemainderDamage1201() {}

    public static int get(ItemStack stack) {
        return stack.has(DataComponents.MAX_DAMAGE) ? Math.max(0, stack.getOrDefault(DataComponents.DAMAGE, 0)) : stack.getDamageValue();
    }

    public static void set(ItemStack stack, int damage) {
        if (stack.has(DataComponents.MAX_DAMAGE)) stack.set(DataComponents.DAMAGE, Math.max(0, damage));
        else stack.setDamageValue(damage);
    }
}
