package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.kylebeep.legacyconnector.core.UncappedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.7.10 gave a mob's max health and attack damage no upper limit; the game's stop at 1024 and 2048, so a boss with 7000 health was born looking
 * nearly dead. Only the instances of hosted legacy mobs are freed ({@code SharedMonsterAttributes.mcc$instance}); every other one is untouched.
 */
@Mixin(AttributeInstance.class)
public abstract class AttributeInstanceUncappedMixin implements UncappedAttribute {
    @Shadow
    private boolean dirty;

    @Unique
    private boolean legacyconnector$uncapped;

    @Override
    public void legacyconnector$uncap() {
        if (!legacyconnector$uncapped) {
            legacyconnector$uncapped = true;
            dirty = true;
        }
    }

    @WrapOperation(method = "calculateValue", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"))
    private double legacyconnector$noUpperLimit(Attribute attribute, double value, Operation<Double> original) {
        double clamped = original.call(attribute, value); // the lower limit and the rule for a value that is not a number stay
        return legacyconnector$uncapped && value > clamped ? value : clamped;
    }
}
