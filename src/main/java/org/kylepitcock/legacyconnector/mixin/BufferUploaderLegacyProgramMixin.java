package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import org.kylepitcock.legacyconnector.core.glsl.FlatShading;
import org.kylepitcock.legacyconnector.core.glsl.LegacyProgramShader;
import org.kylepitcock.legacyconnector.core.glsl.LegacyPrograms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A draw made while a 1.16 mod's own shader program is bound (the mod binds it in its render type's setup, as 1.16 drew with the bound program) uses
 * that program's translated shader for the draw's vertex format instead of the render type's shader; see
 * {@link org.kylepitcock.legacyconnector.v1_16_5.client.Shaders1165}. Nothing changes when no such program is bound. A draw a legacy render state
 * armed for flat shading is made flat first ({@link FlatShading}).
 */
@Mixin(BufferUploader.class)
public abstract class BufferUploaderLegacyProgramMixin {
    @Inject(method = "drawWithShader", at = @At("HEAD"), require = 0)
    private static void legacyconnector$legacyProgram(MeshData mesh, CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread()) return;
        // a legacy render state with flat shading armed it for this draw (FlatShading); before the upload, whichever shader draws
        FlatShading.applyIfArmed(mesh);
        if (!LegacyPrograms.anyCurrent()) return;
        LegacyProgramShader shader = LegacyPrograms.shaderForUploaderDraw(mesh.drawState().format());
        if (shader != null) RenderSystem.setShader(() -> shader);
    }
}
