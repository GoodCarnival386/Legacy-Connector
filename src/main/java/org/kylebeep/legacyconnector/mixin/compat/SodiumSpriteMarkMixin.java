package org.kylebeep.legacyconnector.mixin.compat;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.kylebeep.legacyconnector.client.OwnSpriteUploads;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"): what draws a sprite marks it here first: Sodium itself, and old mods' own drawing
 * when it asks for the icon's place or calls a display list made with it ({@code AtlasUV.markActive}). A sprite a legacy class redraws itself gets the picture
 * that was kept back while nobody drew it ({@link OwnSpriteUploads}) before it is seen. Costs one comparison otherwise; does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.texture.SpriteUtilImpl", remap = false)
public abstract class SodiumSpriteMarkMixin {
    @Inject(method = "markSpriteActive(Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V", at = @At("TAIL"), remap = false, require = 0)
    private void legacyconnector$sendKept(TextureAtlasSprite sprite, CallbackInfo ci) {
        OwnSpriteUploads.marked(sprite.contents());
    }
}
