package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.resources.ResourceLocation;

/** A player class with its own skin texture (1.20.1 {@code AbstractClientPlayer.getSkinTextureLocation()}); {@link LegacyPlayerSkin1201} asks it. */
public interface LegacySkinTexture1201 {
    ResourceLocation getSkinTextureLocation();
}
