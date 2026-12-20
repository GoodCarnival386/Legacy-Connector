package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.ResourceLocation;

/**
 * Minecraft 1.19.2's {@code TextureAtlasSprite.Info} (the name, frame size and animation of a texture an atlas loads), which 1.19.3 folded into
 * {@code SpriteContents}. A Forge 1.19.2 sprite loader is handed one and passes it to the sprite it builds ({@code LegacyAtlasSprite1192}).
 */
public final class LegacySpriteInfo1192 {
    private final ResourceLocation name;
    /** The frame size: 1.19.2's fields, which mods' mixins into the atlas loading set (a texture type's own frame layout). */
    public int width;
    public int height;

    public LegacySpriteInfo1192(ResourceLocation name, int width, int height, AnimationMetadataSection metadata) {
        this.name = name;
        this.width = width;
        this.height = height;
    }

    public ResourceLocation name() {
        return name;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }
}
