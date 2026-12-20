package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.junit.jupiter.api.Test;

class PlayerInfo1192Test {
    /** The getters read the tab overlay's health state by these names; a host that renames them must fail here, not answer 0 in game. */
    @Test
    void theOverlayFieldsTheGettersReadExist() throws Exception {
        PlayerTabOverlay.class.getDeclaredField("healthStates");
        Class<?> hs = Class.forName("net.minecraft.client.gui.components.PlayerTabOverlay$HealthState");
        assertEquals(int.class, hs.getDeclaredField("lastValue").getType());
        assertEquals(int.class, hs.getDeclaredField("displayedValue").getType());
        assertEquals(long.class, hs.getDeclaredField("blinkUntilTick").getType());
    }

    /** What a mod set is what it reads back; with no client (no overlay, no entity) an unset field answers 0, as the 1.19.2 field started. */
    @Test
    void aSetValueWinsAndNoClientAnswersZero() {
        PlayerInfo info = new PlayerInfo(new GameProfile(UUID.randomUUID(), "p"), false);
        assertEquals(0, PlayerInfo1192.getLastHealth(info));
        assertEquals(0, PlayerInfo1192.getDisplayHealth(info));
        assertEquals(0L, PlayerInfo1192.getHealthBlinkTime(info));
        PlayerInfo1192.setLastHealth(info, 17);
        PlayerInfo1192.setDisplayHealth(info, 12);
        PlayerInfo1192.setHealthBlinkTime(info, 40L);
        PlayerInfo1192.setLastHealthTime(info, 5L);
        assertEquals(17, PlayerInfo1192.getLastHealth(info));
        assertEquals(12, PlayerInfo1192.getDisplayHealth(info));
        assertEquals(40L, PlayerInfo1192.getHealthBlinkTime(info));
        assertEquals(5L, PlayerInfo1192.getLastHealthTime(info));
    }
}
