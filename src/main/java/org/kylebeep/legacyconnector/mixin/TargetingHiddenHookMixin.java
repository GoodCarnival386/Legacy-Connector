package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites1122.TARGET_HIDDEN}): 1.12.2 coremods put a hook first in {@code EntityAITarget.isSuitableTarget}that
 * decides whether the target suits the mob; how far the mob looks stays the game's (1.12.2 asked that elsewhere). A no-op without such a hook.
 */
@CoremodHook
@Mixin(TargetingConditions.class)
public abstract class TargetingHiddenHookMixin {
    @Shadow
    private double range;
    @Shadow
    private boolean testInvisible;

    @Inject(method = "test", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodTargetHidden(LivingEntity attacker, LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (!CoremodSites1122.TARGET_HIDDEN.listed() || !(attacker instanceof Mob mob)) return;
        Boolean suits = CoremodSites1122.targetSuits(mob, target);
        if (suits == null) return;
        double reach = Math.max(range * (testInvisible ? target.getVisibilityPercent(mob) : 1.0), 2.0);
        cir.setReturnValue(suits && (range <= 0.0 || mob.distanceToSqr(target) <= reach * reach));
    }
}
