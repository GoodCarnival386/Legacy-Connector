package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.resources.ResourceLocation;

/** A player class with its own cape texture (1.20.1 {@code AbstractClientPlayer.getCloakTextureLocation()}); {@link LegacyPlayerSkin1201} asks it. */
public interface LegacyCloakTexture1201 {
    ResourceLocation getCloakTextureLocation();
}
