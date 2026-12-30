package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_7_10.client.AtlasUV;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game writes the quads of an item model itself: with Sodium only into a buffer Sodium can't write to, where it marks no sprite ({@link AtlasUV#markDrawn}). */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererDrawnSpritesMixin {
    @Inject(method = "renderQuadList", at = @At("HEAD"), require = 0)
    private void legacyconnector$markDrawn(PoseStack pose, VertexConsumer buffer, List<BakedQuad> quads, ItemStack stack, int light, int overlay, CallbackInfo ci) {
        AtlasUV.markDrawn(quads);
    }
}
