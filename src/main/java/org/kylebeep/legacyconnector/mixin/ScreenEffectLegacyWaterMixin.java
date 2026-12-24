package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.kylebeep.legacyconnector.client.LegacyWaterOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The underwater picture inside a legacy mod's own water, where the game draws its own: before the fire ({@link LegacyWaterOverlay}). */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectLegacyWaterMixin {
    @Inject(method = "renderScreenEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
    private static void legacyconnector$legacyWater(Minecraft minecraft, PoseStack pose, CallbackInfo ci) {
        LegacyWaterOverlay.draw(minecraft.player, pose);
    }
}
