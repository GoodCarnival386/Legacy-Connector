package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import org.kylebeep.legacyconnector.client.OwnShadowAndFire;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.7.10 and 1.12.2 drew an entity's shadow and flames in {@code Render.doRenderShadowAndFire}, which mods override to leave them out (ghosts, projectiles)
 * or to draw their own. {@code EntityRenderDispatcher.render} draws both after the entity: the legacy renderer is asked once, at the flames, and its answer
 * kept for the shadow.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityShadowAndFireMixin {
    @Unique
    private static final String LEGACYCONNECTOR$RENDER = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
    /** The entity whose renderer left the shadow out, until its shadow is asked for (render thread only). */
    @Unique
    private Entity legacyconnector$noShadow;

    @WrapOperation(method = LEGACYCONNECTOR$RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;displayFireAnimation()Z"))
    private boolean legacyconnector$ownFlames(Entity entity, Operation<Boolean> original, Entity rendered, double x, double y, double z, float yaw, float partialTicks,
            PoseStack pose, MultiBufferSource buffers, int light) {
        legacyconnector$noShadow = null;
        if (((EntityRenderDispatcher) (Object) this).getRenderer(entity) instanceof OwnShadowAndFire own && !own.mcc$shadowAndFire(entity, partialTicks, pose, buffers, light)) {
            legacyconnector$noShadow = entity;
            return false;
        }
        return original.call(entity);
    }

    @WrapOperation(method = LEGACYCONNECTOR$RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;renderShadow(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;FFLnet/minecraft/world/level/LevelReader;F)V"))
    private void legacyconnector$ownShadow(PoseStack pose, MultiBufferSource buffers, Entity entity, float weight, float partialTicks, LevelReader level, float radius,
            Operation<Void> original) {
        if (legacyconnector$noShadow == entity) return;
        original.call(pose, buffers, entity, weight, partialTicks, level, radius);
    }
}
