package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.core.LegacyEffectTicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The vanilla effects 1.20.1 ticked in {@code MobEffect.applyEffectTick} itself (poison, wither, regeneration, hunger, saturation, instant health and
 * damage) override it in 1.21.1 without calling it, so legacy mods' injections into the base method never ran for them. Each override first runs the
 * base method, as the 1.20.1 tick did; when a legacy handler cancelled, the effect's own action is skipped and the effect stays ({@link LegacyEffectTicks}).
 * Bad omen overrode the method in 1.20.1 too, and absorption and raid omen did not tick through it: they are left alone.
 */
@Mixin(targets = {
        "net.minecraft.world.effect.PoisonMobEffect",
        "net.minecraft.world.effect.WitherMobEffect",
        "net.minecraft.world.effect.RegenerationMobEffect",
        "net.minecraft.world.effect.HungerMobEffect",
        "net.minecraft.world.effect.SaturationMobEffect",
        "net.minecraft.world.effect.HealOrHarmMobEffect"})
public abstract class MobEffectBaseTickMixin extends MobEffect {
    protected MobEffectBaseTickMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "applyEffectTick", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$baseTick(LivingEntity entity, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        LegacyEffectTicks.begin();
        super.applyEffectTick(entity, amplifier);
        if (LegacyEffectTicks.end()) cir.setReturnValue(true);
    }
}
