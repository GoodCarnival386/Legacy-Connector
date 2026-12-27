package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesMore1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesResults1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coremod hook sites (generic, {@code CoremodSitesResults1122.WATER_SLOW_DOWN}, {@code ELYTRA_START}, {@code ELYTRA_END}): 1.12.2 coremods change the drag of
 * an entity in water and run a hook at both ends of the elytra update (one that sets the gliding flag again after the game took it). A no-op without such a hook.
 */
@CoremodHook
@Mixin(LivingEntity.class)
public abstract class LivingEntityResultsHook1122Mixin {
    @ModifyReturnValue(method = "getWaterSlowDown", at = @At("RETURN"), require = 0)
    private float legacyconnector$coremodWaterSlowDown(float value) {
        return CoremodSitesResults1122.WATER_SLOW_DOWN.listed() ? CoremodSitesResults1122.waterSlowDown((LivingEntity) (Object) this, value) : value;
    }

    @Inject(method = "updateFallFlying", at = @At("HEAD"), require = 0)
    private void legacyconnector$coremodElytraStart(CallbackInfo ci) {
        if (CoremodSitesResults1122.ELYTRA_START.listed()) CoremodSitesMore1122.entityFires(CoremodSitesResults1122.ELYTRA_START, (LivingEntity) (Object) this);
    }

    @Inject(method = "updateFallFlying", at = @At("TAIL"), require = 0)
    private void legacyconnector$coremodElytraEnd(CallbackInfo ci) {
        if (CoremodSitesResults1122.ELYTRA_END.listed()) CoremodSitesMore1122.entityFires(CoremodSitesResults1122.ELYTRA_END, (LivingEntity) (Object) this);
    }
}
