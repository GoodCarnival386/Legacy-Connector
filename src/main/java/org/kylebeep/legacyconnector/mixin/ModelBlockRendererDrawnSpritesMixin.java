package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import org.kylebeep.legacyconnector.v1_7_10.client.AtlasUV;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game writes the quads of a single block model itself: with Sodium only into a buffer Sodium can't write to, where it marks no sprite ({@link AtlasUV#markDrawn}). */
@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererDrawnSpritesMixin {
    @Inject(method = "renderQuadList", at = @At("HEAD"), require = 0)
    private static void legacyconnector$markDrawn(PoseStack.Pose pose, VertexConsumer buffer, float red, float green, float blue, List<BakedQuad> quads, int light, int overlay,
            CallbackInfo ci) {
        AtlasUV.markDrawn(quads);
    }
}
