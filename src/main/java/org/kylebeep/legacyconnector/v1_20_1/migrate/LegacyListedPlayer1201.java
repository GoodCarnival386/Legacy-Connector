package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** Whether the player has a list entry: what 1.20.1's {@code isCapeLoaded()} answered. {@code PlayerSkinLegacy1201Mixin} implements it. */
public interface LegacyListedPlayer1201 {
    boolean legacyconnector$listed();
}
