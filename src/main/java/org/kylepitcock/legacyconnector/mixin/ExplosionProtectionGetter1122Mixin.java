package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Explosion;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The blast knockback 1.12.2 mods' hooks on {@code EnchantmentProtection.getBlastDamageReduction} leave ({@code EnchantmentGetters1122}); local 24 is the
 * factor before the entity's resistance, as in {@code ExplosionKnockbackHookMixin}.
 */
@Mixin(Explosion.class)
public abstract class ExplosionProtectionGetter1122Mixin {
    @WrapOperation(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"), require = 0)
    private double legacyconnector$hookedKnockback(LivingEntity entity, Holder<Attribute> attribute, Operation<Double> original, @Local(index = 24) double factor) {
        double resistance = original.call(entity, attribute);
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.blastResistance(entity, factor, resistance) : resistance;
    }
}
