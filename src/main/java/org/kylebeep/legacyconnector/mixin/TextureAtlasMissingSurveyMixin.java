package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.core.client.MissingTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Tells the drawing survey about a sprite that is not in the atlas ({@link MissingTextures}); the answer stays as it is. */
@Mixin(TextureAtlas.class)
public abstract class TextureAtlasMissingSurveyMixin {
    @Shadow
    private TextureAtlasSprite missingSprite;

    @ModifyReturnValue(method = "getSprite", at = @At("RETURN"), require = 0)
    private TextureAtlasSprite legacyconnector$heard(TextureAtlasSprite sprite, ResourceLocation name) {
        if (MissingTextures.watching && sprite == missingSprite) MissingTextures.sprite(((TextureAtlas) (Object) this).location(), name);
        return sprite;
    }
}
