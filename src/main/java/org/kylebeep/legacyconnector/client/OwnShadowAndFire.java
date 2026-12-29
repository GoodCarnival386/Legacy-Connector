package org.kylebeep.legacyconnector.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;

/** A renderer whose legacy one may draw the shadow and the flames of an entity itself, or leave them out ({@code Render.doRenderShadowAndFire}). */
public interface OwnShadowAndFire {
    /** Runs the legacy renderer's own method, if it has one, with the pose at the entity. Whether the game is to draw both, as the old base method did. */
    boolean mcc$shadowAndFire(Entity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light);
}
