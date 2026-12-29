package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A 1.12.2 mod's mob has one lead. In 1.12.2 the renderer of the living drew it; since 1.21 the base of all renderers does, so a mob drawn by its legacy
 * renderer had both. Client only.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererOneLead1122Mixin {
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderLeash(Lnet/minecraft/world/entity/Entity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;)V"), require = 0)
    private boolean legacyconnector$oneLead1122(EntityRenderer<?> self, Entity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, Entity holder) {
        return !(self instanceof LegacyEntityRenderer1122 legacy && legacy.mcc$leadTaken());
    }
}
