package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.kylepitcock.legacyconnector.client.WorldLastDepth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tells {@link WorldLastDepth} that the translucent blocks come next. The call is wrapped, not the method: a renderer mod replaces the method's body. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererTranslucentDepthMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderSectionLayer(Lnet/minecraft/client/renderer/RenderType;DDDLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"),
            require = 0)
    private void legacyconnector$beforeTranslucent(LevelRenderer self, RenderType type, double x, double y, double z, Matrix4f frustum, Matrix4f projection,
                                                   Operation<Void> original) {
        if (type == RenderType.translucent()) WorldLastDepth.beforeTranslucent();
        original.call(self, type, x, y, z, frustum, projection);
    }
}
