package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import org.kylepitcock.legacyconnector.core.glsl.UniformCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link UniformCache} (off by default) which program is really bound and of uniform calls made while one of its programs is left bound. */
@Mixin(GlStateManager.class)
public abstract class UniformCacheProgramMixin {
    @Inject(method = "_glUseProgram", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL20;glUseProgram(I)V", remap = false), require = 0)
    private static void legacyconnector$binding(int program, CallbackInfo ci) {
        if (UniformCache.ON) UniformCache.binding(program);
    }

    @Inject(method = {"_glUniform1(ILjava/nio/IntBuffer;)V", "_glUniform1i(II)V", "_glUniform1(ILjava/nio/FloatBuffer;)V", "_glUniform2(ILjava/nio/IntBuffer;)V",
            "_glUniform2(ILjava/nio/FloatBuffer;)V", "_glUniform3(ILjava/nio/IntBuffer;)V", "_glUniform3(ILjava/nio/FloatBuffer;)V",
            "_glUniform4(ILjava/nio/IntBuffer;)V", "_glUniform4(ILjava/nio/FloatBuffer;)V", "_glUniformMatrix2(IZLjava/nio/FloatBuffer;)V",
            "_glUniformMatrix3(IZLjava/nio/FloatBuffer;)V", "_glUniformMatrix4(IZLjava/nio/FloatBuffer;)V"}, at = @At("HEAD"), require = 0)
    private static void legacyconnector$uniform(CallbackInfo ci) {
        if (UniformCache.ON) UniformCache.foreign();
    }
}
