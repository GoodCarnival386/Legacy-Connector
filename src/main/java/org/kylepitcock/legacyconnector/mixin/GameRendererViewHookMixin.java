package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.kylepitcock.legacyconnector.v1_7_10.client.CoremodClientSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook sites (generic, {@code CoremodSites.Client.PROJECTION_TURN} and {@code VIEW_SHIFT}): 1.7.10 coremods drew GL transforms into
 * {@code EntityRenderer.setupCameraTransform} right after {@code gluPerspective} and right after the view bob. 1.21's {@code renderLevel} builds the
 * same chain: the projection matrix, then the hurt and bob transforms multiplied into it. The first place turns the projection matrix the level is
 * drawn with (not the hand's, which 1.7.10 set up apart); the second follows {@code bobView} (called only while view bobbing is on, as 1.7.10's
 * {@code setupViewBobbing}). A no-op without such a hook. Client only.
 */
@CoremodHook
@Mixin(GameRenderer.class)
public abstract class GameRendererViewHookMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;getProjectionMatrix(D)Lorg/joml/Matrix4f;"), require = 0)
    private Matrix4f legacyconnector$coremodProjectionTurn(GameRenderer self, double fov, Operation<Matrix4f> original) {
        Matrix4f projection = original.call(self, fov);
        if (!CoremodSites.Client.PROJECTION_TURN.listed()) return projection;
        Matrix4f turn = CoremodClientSites.drawnBy(CoremodSites.Client.PROJECTION_TURN, self.getMainCamera().getPartialTickTime());
        return turn == null ? projection : projection.mul(turn);
    }

    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lcom/mojang/blaze3d/vertex/PoseStack;F)V"), require = 0)
    private void legacyconnector$coremodViewShift(GameRenderer self, PoseStack pose, float partialTick, Operation<Void> original) {
        original.call(self, pose, partialTick);
        if (!CoremodSites.Client.VIEW_SHIFT.listed()) return;
        Matrix4f shift = CoremodClientSites.drawnBy(CoremodSites.Client.VIEW_SHIFT, partialTick);
        if (shift != null) pose.last().pose().mul(shift);
    }
}
