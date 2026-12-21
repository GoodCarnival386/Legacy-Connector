package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.kylepitcock.legacyconnector.client.SecondWorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Diagnostics of a whole second view (client/SecondWorldView): the matrices each batch of the frame is drawn with. Free outside such a frame. */
@Mixin(MultiBufferSource.BufferSource.class)
public abstract class SecondViewFlushProbeMixin {
    @Inject(method = "endBatch(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/BufferBuilder;)V", at = @At("HEAD"), require = 0)
    private void legacyconnector$secondViewFlush(RenderType type, BufferBuilder builder, CallbackInfo ci) {
        if (SecondWorldView.drawingWholeView()) SecondWorldView.probeFlush(type);
    }
}
