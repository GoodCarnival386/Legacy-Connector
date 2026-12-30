package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.v1_7_10.client.OwnLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"): Sodium joins the light of a model's corner with the world's itself, as the game does; a corner whose renderer set a
 * light of its own keeps that alone ({@link OwnLight}). Does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = {"net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext",
        "net.caffeinemc.mods.sodium.client.render.frapi.render.ItemRenderContext"}, remap = false)
public abstract class SodiumOwnLightMixin {
    @ModifyArg(method = "shadeQuad", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/caffeinemc/mods/sodium/client/render/frapi/helper/ColorHelper;maxBrightness(II)I"), index = 1, remap = false, require = 0)
    private int legacyconnector$ownLight(int baked, int world) {
        return OwnLight.is(baked) ? baked : world;
    }
}
