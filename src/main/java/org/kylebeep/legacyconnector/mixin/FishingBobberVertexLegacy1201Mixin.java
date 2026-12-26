package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code FishingHookRenderer.vertex(consumer, pose, normal, light, x, y, u, v)}, put back for mods that draw the bobber themselves through a
 * shadow of it (E row); 1.21.1's takes the pose with both matrices. Applied before mods' mixins (priority).
 */
@Mixin(value = FishingHookRenderer.class, priority = 100)
public abstract class FishingBobberVertexLegacy1201Mixin {
    private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, int light, float x, int y, int u, int v) {
        Vector3f up = normal.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        consumer.addVertex(pose, x - 0.5F, y - 0.5F, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(up.x(), up.y(), up.z());
    }
}
