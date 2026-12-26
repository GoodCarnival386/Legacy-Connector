package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.FogRenderer;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyDimensionEffects1122;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyDimensionEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The fog turns dark near the bottom of the world; up to 1.12.2 a dimension's provider said over which height ({@code getVoidFogYFactor}), now the level data does. */
@Mixin(FogRenderer.class)
public abstract class FogRendererVoidFactorMixin {
    @ModifyExpressionValue(method = "setupColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;getClearColorScale()F"), require = 0)
    private static float legacyconnector$providersVoidFactor(float current) {
        return LegacyDimensionEffects1122.voidFogFactor(LegacyDimensionEffects.voidFogFactor(current));
    }
}
