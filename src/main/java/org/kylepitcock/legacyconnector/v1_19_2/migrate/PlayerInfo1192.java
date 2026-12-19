package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Map;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * 1.19.2 {@code PlayerInfo}'s tab-list health fields ({@code lastHealth}, {@code displayHealth}, {@code lastHealthTime}, {@code healthBlinkTime}) with their
 * getters and setters. 1.20 moved the tab-list heart state into the overlay ({@code PlayerTabOverlay.HealthState}); mods that draw the tab hearts
 * themselves keep their state in these fields, so each player entry keeps them here, 0 until set, as the 1.19.2 fields started.
 */
public final class PlayerInfo1192 {
    private PlayerInfo1192() {}

    private static final class Health {
        int lastHealth;
        int displayHealth;
        long lastHealthTime;
        long healthBlinkTime;
    }

    private static final Map<PlayerInfo, Health> HEALTH = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private static Health of(PlayerInfo info) {
        return HEALTH.computeIfAbsent(info, i -> new Health());
    }

    private static Health peek(PlayerInfo info) {
        return info == null ? null : HEALTH.get(info);
    }

    public static int getLastHealth(PlayerInfo info) {
        Health h = peek(info);
        return h == null ? 0 : h.lastHealth;
    }

    public static void setLastHealth(PlayerInfo info, int value) {
        of(info).lastHealth = value;
    }

    public static int getDisplayHealth(PlayerInfo info) {
        Health h = peek(info);
        return h == null ? 0 : h.displayHealth;
    }

    public static void setDisplayHealth(PlayerInfo info, int value) {
        of(info).displayHealth = value;
    }

    public static long getLastHealthTime(PlayerInfo info) {
        Health h = peek(info);
        return h == null ? 0L : h.lastHealthTime;
    }

    public static void setLastHealthTime(PlayerInfo info, long value) {
        of(info).lastHealthTime = value;
    }

    public static long getHealthBlinkTime(PlayerInfo info) {
        Health h = peek(info);
        return h == null ? 0L : h.healthBlinkTime;
    }

    public static void setHealthBlinkTime(PlayerInfo info, long value) {
        of(info).healthBlinkTime = value;
    }
}
