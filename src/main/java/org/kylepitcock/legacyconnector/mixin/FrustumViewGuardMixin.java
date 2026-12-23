package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.FrustumIntersection;
import org.kylepitcock.legacyconnector.client.ViewGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The step back that brings the camera's cube into view ends also for a view that never holds it ({@link ViewGuard}). */
@Mixin(Frustum.class)
public abstract class FrustumViewGuardMixin {
    @Shadow private double camX;
    @Shadow private double camY;
    @Shadow private double camZ;
    @Unique private int legacyconnector$steps;

    @Inject(method = "offsetToFullyIncludeCameraCube", at = @At("HEAD"), require = 0)
    private void legacyconnector$countSteps(int size, CallbackInfoReturnable<Frustum> cir) {
        legacyconnector$steps = 0;
    }

    @WrapOperation(method = "offsetToFullyIncludeCameraCube", at = @At(value = "INVOKE", target = "Lorg/joml/FrustumIntersection;intersectAab(FFFFFF)I", remap = false),
            require = 0)
    private int legacyconnector$endSteps(FrustumIntersection view, float x0, float y0, float z0, float x1, float y1, float z1, Operation<Integer> original) {
        int seen = original.call(view, x0, y0, z0, x1, y1, z1);
        if (seen == FrustumIntersection.INSIDE || ++legacyconnector$steps <= ViewGuard.MAX_STEPS) return seen;
        ViewGuard.endless(camX, camY, camZ);
        return FrustumIntersection.INSIDE;
    }
}
