package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.20.1's four skin getters of {@code AbstractClientPlayer} are one {@code getSkin()} record in 1.21.1. A mod's player class that overrides one of them
 * carries its marker interface, and what the override answers goes into the record. A player without a marker gets the game's record back after four
 * {@code instanceof} tests. While one player is being asked, its {@code getSkin()} answers the game's record, so an override that calls {@code super},
 * or a call that leads back to {@code getSkin()}, ends.
 */
public final class LegacyPlayerSkin1201 {
    private LegacyPlayerSkin1201() {}

    private static final ThreadLocal<Object> ASKING = new ThreadLocal<>();

    /** The record of {@code player}: {@code game}, with what the player's own getters answer. */
    public static PlayerSkin apply(Object player, PlayerSkin game) {
        if (!(player instanceof LegacySkinTexture1201 || player instanceof LegacyCloakTexture1201 || player instanceof LegacyCapeLoaded1201
                || player instanceof LegacyModelName1201)) return game;
        Object before = ASKING.get();
        if (before == player) return game;
        ASKING.set(player);
        try {
            ResourceLocation texture = player instanceof LegacySkinTexture1201 own ? own.getSkinTextureLocation() : game.texture();
            // 1.20.1's cape layer drew the cape only if isCapeLoaded() and getCloakTextureLocation() was not null
            ResourceLocation cape = null;
            boolean loaded = player instanceof LegacyCapeLoaded1201 own ? own.isCapeLoaded()
                    : player instanceof LegacyListedPlayer1201 entry && entry.legacyconnector$listed();
            if (loaded) cape = player instanceof LegacyCloakTexture1201 own ? own.getCloakTextureLocation() : game.capeTexture();
            PlayerSkin.Model model = player instanceof LegacyModelName1201 own ? PlayerSkin.Model.byName(own.getModelName()) : game.model();
            return new PlayerSkin(texture, game.textureUrl(), cape, game.elytraTexture(), model, game.secure());
        } finally {
            restore(before);
        }
    }

    private static void restore(Object before) {
        if (before == null) ASKING.remove();
        else ASKING.set(before);
    }

    private static PlayerSkin gameSkin(AbstractClientPlayer player) {
        Object before = ASKING.get();
        ASKING.set(player);
        try {
            return player.getSkin();
        } finally {
            restore(before);
        }
    }

    /** {@code super.getSkinTextureLocation()}. */
    public static ResourceLocation gameTexture(AbstractClientPlayer player) {
        return gameSkin(player).texture();
    }

    /** {@code super.getCloakTextureLocation()}. */
    public static ResourceLocation gameCloak(AbstractClientPlayer player) {
        return gameSkin(player).capeTexture();
    }

    /** {@code super.isCapeLoaded()}: 1.20.1 answered whether the player had a list entry. */
    public static boolean gameCapeLoaded(AbstractClientPlayer player) {
        return ((LegacyListedPlayer1201) player).legacyconnector$listed();
    }

    /** {@code super.getModelName()}. */
    public static String gameModelName(AbstractClientPlayer player) {
        return gameSkin(player).model().id();
    }
}
