package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Round4Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Up to 1.20.6 a crossbow's charge time and use duration did not ask who holds it: {@code CrossbowItem.getChargeDuration(stack)} was 25 ticks minus 5 per
 * Quick Charge level. 1.21.1 asks the stack's enchantments with the shooter's random, and throws for an enchanted crossbow without a shooter. Translated code
 * has no shooter to give ({@code stack.getUseDuration()}, {@code item.getUseDuration(stack)}): without one the old answer is given. With a shooter nothing
 * changes, and other mods' hooks of {@code getChargeDuration} run as before.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowChargeNoShooter1201Mixin {
    @WrapOperation(method = "getChargeDuration", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;modifyCrossbowChargingTime(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;F)F"))
    private static float legacyconnector$noShooter(ItemStack stack, LivingEntity shooter, float seconds, Operation<Float> original) {
        // the caller multiplies by 20 and rounds down: 25 - 5n ticks are whole quarters of a second, exact as floats
        return shooter != null ? original.call(stack, shooter, seconds) : Round4Compat.crossbowChargeDuration(stack) / 20.0F;
    }
}
