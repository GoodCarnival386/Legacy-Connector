package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;
import org.kylebeep.legacyconnector.v1_7_10.bridge.Enchantments1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.4.7 to 1.12.2 mod enchantments that override {@code Enchantment.getTranslatedName(level)} (a fixed name, no language entry) show that name:
 * the modern tooltip name is {@code Enchantment.getFullname}, which only reads the translation key. A no-op for every other enchantment.
 */
@Mixin(Enchantment.class)
public abstract class EnchantmentNames1710Mixin {
    @Inject(method = "getFullname", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$legacyEnchantmentName(Holder<Enchantment> enchantment, int level, CallbackInfoReturnable<Component> cir) {
        Component name = Enchantments1710.legacyName(enchantment, level);
        if (name == null) name = org.kylebeep.legacyconnector.v1_12_2.bridge.Enchantments1122.ownName(enchantment, level);
        if (name != null) cir.setReturnValue(name);
    }
}
