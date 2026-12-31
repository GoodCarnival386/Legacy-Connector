package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A few rows of the table that the two versions, or the two phases of an element, do not share. */
class HudGlStateTableTest {
    @Test
    void theElementsDiffer1710() {
        assertEquals(HudGlState.State.BLEND, HudGlState.of1710("CROSSHAIRS", false));
        assertEquals(HudGlState.State.PLAIN, HudGlState.of1710("CROSSHAIRS", true));
        assertEquals(HudGlState.State.BLEND, HudGlState.of1710("EXPERIENCE", true));
        assertEquals(HudGlState.State.BLEND_NO_ALPHA, HudGlState.of1710("CHAT", false));
        assertEquals(HudGlState.State.PLAIN, HudGlState.of1710("PLAYER_LIST", true));
    }

    @Test
    void theElementsDiffer1122() {
        assertEquals(HudGlState.State.PLAIN, HudGlState.of1122("CROSSHAIRS", false, () -> true, false, () -> false));
        assertEquals(HudGlState.State.BLEND_INVERT, HudGlState.of1122("CROSSHAIRS", true, () -> true, false, () -> false));
        assertEquals(HudGlState.State.BLEND, HudGlState.of1122("CROSSHAIRS", true, () -> false, false, () -> false));
        assertEquals(HudGlState.State.PLAIN, HudGlState.of1122("TEXT", true, () -> true, true, () -> false));
        assertEquals(HudGlState.State.BLEND_NO_ALPHA, HudGlState.of1122("CHAT", false, () -> true, false, () -> false));
        assertEquals(HudGlState.State.BLEND, HudGlState.of1122("PLAYER_LIST", true, () -> true, false, () -> false));
    }

    /** The text's backgrounds left blending off; an effect's icon switched it on again. */
    @Test
    void theIconsFollowTheTextsRows1122() {
        assertEquals(HudGlState.State.BLEND, HudGlState.of1122("POTION_ICONS", false, () -> true, false, () -> false));
        assertEquals(HudGlState.State.PLAIN, HudGlState.of1122("POTION_ICONS", false, () -> true, true, () -> true));
        assertEquals(HudGlState.State.BLEND, HudGlState.of1122("POTION_ICONS", true, () -> true, true, () -> true));
        assertEquals(HudGlState.State.PLAIN, HudGlState.of1122("POTION_ICONS", true, () -> true, true, () -> false));
        assertEquals(HudGlState.State.BLEND, HudGlState.of1122("SUBTITLES", false, () -> true, true, () -> true));
        assertEquals(HudGlState.State.PLAIN, HudGlState.of1122("SUBTITLES", true, () -> true, true, () -> false));
    }
}
