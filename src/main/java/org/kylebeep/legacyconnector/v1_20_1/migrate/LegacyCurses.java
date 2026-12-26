package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.apache.commons.lang3.mutable.MutableBoolean;

/**
 * 1.20.1's {@code EnchantmentHelper.hasBindingCurse(stack)} and {@code hasVanishingCurse(stack)}, put back for mods' hooks: 1.21.1 asks
 * {@code has(stack, PREVENT_ARMOR_CHANGE or PREVENT_EQUIPMENT_DROP)} in their place. The game's answer passes through the old methods and what a hook
 * makes of it counts.
 */
public final class LegacyCurses {
    /** The game's answer while an old method runs for it; null outside (a mod asks the old method itself). Any thread. */
    private static final ThreadLocal<Boolean> GAME = new ThreadLocal<>();

    private LegacyCurses() {}

    /** {@code EnchantmentHelper.has} answered {@code game}: the same question put to the old method, if there is one for this effect. */
    public static boolean ask(ItemStack stack, DataComponentType<?> effect, boolean game, Predicate<ItemStack> binding, Predicate<ItemStack> vanishing) {
        if (effect == EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) return through(stack, game, binding);
        if (effect == EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP) return through(stack, game, vanishing);
        return game;
    }

    static boolean through(ItemStack stack, boolean game, Predicate<ItemStack> old) {
        Boolean outer = GAME.get();
        GAME.set(game);
        try {
            return old.test(stack);
        } finally {
            if (outer == null) GAME.remove();
            else GAME.set(outer);
        }
    }

    /** The body of {@code hasBindingCurse}. */
    public static boolean binding(ItemStack stack) {
        return body(stack, () -> EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
    }

    /** The body of {@code hasVanishingCurse}. */
    public static boolean vanishing(ItemStack stack) {
        return body(stack, () -> EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP);
    }

    private static boolean body(ItemStack stack, Supplier<DataComponentType<?>> effect) {
        Boolean game = GAME.get();
        if (game != null) {
            // answered once: a hook that asks about another stack gets that stack's own answer
            GAME.remove();
            return game;
        }
        DataComponentType<?> type = effect.get();
        MutableBoolean found = new MutableBoolean();
        EnchantmentHelper.runIterationOnItem(stack, (enchantment, level) -> {
            if (enchantment.value().effects().has(type)) found.setTrue();
        });
        return found.booleanValue();
    }
}
