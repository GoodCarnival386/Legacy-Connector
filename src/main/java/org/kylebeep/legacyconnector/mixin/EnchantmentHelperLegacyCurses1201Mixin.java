package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyCurses;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.20.1's {@code hasBindingCurse} and {@code hasVanishingCurse} for mods' hooks (E and M rows; {@link LegacyCurses}). Applied before mods' mixins (priority). */
@Mixin(value = EnchantmentHelper.class, priority = 100)
public abstract class EnchantmentHelperLegacyCurses1201Mixin {
    private static boolean lc$hasBindingCurse(ItemStack stack) {
        return LegacyCurses.binding(stack);
    }

    private static boolean lc$hasVanishingCurse(ItemStack stack) {
        return LegacyCurses.vanishing(stack);
    }

    @ModifyReturnValue(method = "has", at = @At("RETURN"), require = 0)
    private static boolean legacyconnector$throughTheOldMethods(boolean game, ItemStack stack, DataComponentType<?> effect) {
        return LegacyCurses.ask(stack, effect, game, EnchantmentHelperLegacyCurses1201Mixin::lc$hasBindingCurse,
                EnchantmentHelperLegacyCurses1201Mixin::lc$hasVanishingCurse);
    }
}
