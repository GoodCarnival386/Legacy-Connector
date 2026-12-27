package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Stack;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * NeoForge's armour step and Resistance/protection step read the damage container that only {@code hurt} pushes, and threw
 * {@code EmptyStackException} when called on their own. Mods of every old version call them that way (a 1.12 damage system, or a mob whose own
 * damageEntity asks for the potion and enchantment share): outside a hit they now get a container of their own for the call.
 */
@Mixin(LivingEntity.class)
public abstract class DamageContainerOutsideHurtMixin {
    @Shadow
    protected Stack<DamageContainer> damageContainers;

    @WrapMethod(method = "getDamageAfterMagicAbsorb")
    private float legacyconnector$magicOutsideHurt(DamageSource source, float amount, Operation<Float> original) {
        if (!damageContainers.isEmpty()) return original.call(source, amount);
        damageContainers.push(new DamageContainer(source, amount));
        try {
            return original.call(source, amount);
        } finally {
            damageContainers.pop();
        }
    }

    @WrapMethod(method = "actuallyHurt")
    private void legacyconnector$hurtOutsideHurt(DamageSource source, float amount, Operation<Void> original) {
        if (!damageContainers.isEmpty()) {
            original.call(source, amount);
            return;
        }
        damageContainers.push(new DamageContainer(source, amount));
        try {
            original.call(source, amount);
        } finally {
            damageContainers.pop();
        }
    }
}
