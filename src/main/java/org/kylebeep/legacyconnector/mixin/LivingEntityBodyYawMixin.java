package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.core.BodyYaw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The body yaw stays in the look yaw's turn, as legacy mods read it ({@link BodyYaw}); the tick then brings the previous value along itself. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityBodyYawMixin {
    @Shadow
    public float yBodyRot;

    @Inject(method = "tickHeadTurn", at = @At("RETURN"))
    private void legacyconnector$sameTurn(float yRot, float animStep, CallbackInfoReturnable<Float> cir) {
        yBodyRot = BodyYaw.near(yBodyRot, ((LivingEntity) (Object) this).getYRot());
    }
}
