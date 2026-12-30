package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** A player class with its own answer to whether the cape is loaded (1.20.1 {@code AbstractClientPlayer.isCapeLoaded()}); {@link LegacyPlayerSkin1201} asks it. */
public interface LegacyCapeLoaded1201 {
    boolean isCapeLoaded();
}
