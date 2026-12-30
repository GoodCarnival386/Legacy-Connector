package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import org.kylebeep.legacyconnector.core.glsl.RenderModes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While a legacy mod has set GL's feedback or selection mode ({@code glRenderMode}) no mesh is drawn: {@link RenderModes} takes it. Before the hooks
 * that set a draw's state (priority).
 */
@Mixin(value = BufferUploader.class, priority = 1500)
public abstract class BufferUploaderRenderModeMixin {
    @Inject(method = {"drawWithShader", "draw"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$renderMode(MeshData mesh, CallbackInfo ci) {
        if (RenderModes.collecting() && RenderModes.take(mesh)) ci.cancel();
    }
}
