package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.client.LegacySplitSheets;

/** The pictures old mob models are drawn with: under a path both games know, but with another picture, the old one's equal is asked for. */
class OldMobPicturesTest {
    private static String now(String path) {
        return TextureLocations.modern("minecraft", "textures/entity/" + path + ".png").getPath().replace("textures/", "").replace(".png", "");
    }

    /** 1.6 to 1.8 had the villager's head below a zombie's skin, 1.9 to 1.12.2 a skin of its own; both lie elsewhere than today's. */
    @Test
    void eachZombieVillagerHasItsOwnLayout() {
        assertEquals("entity/zombie/zombie_villager", now("zombie/zombie_villager"), "the sheet made under the old name");
        assertEquals(LegacySplitSheets.ZOMBIE_VILLAGER, now("zombie_villager/zombie_villager"));
    }

    /** 1.12.2's shulker_purple.png is, pixel for pixel, today's shulker.png. */
    @Test
    void theUndyedShulkerWasThePurpleOne() {
        assertEquals("entity/shulker/shulker", now("shulker/shulker_purple"));
        assertEquals("entity/shulker/shulker_magenta", now("shulker/shulker_magenta"));
    }
}
