package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** A player class with its own model name ("default" or "slim") (1.20.1 {@code AbstractClientPlayer.getModelName()}); {@link LegacyPlayerSkin1201} asks it. */
public interface LegacyModelName1201 {
    String getModelName();
}
