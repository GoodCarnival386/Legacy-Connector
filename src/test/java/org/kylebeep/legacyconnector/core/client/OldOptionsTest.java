package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The options of 1.7.10 and 1.12.2: the button texts of GameSettings.getKeyBinding, and the values the modern options take. */
class OldOptionsTest {
    private static String text(String option, float value, float part, float max) {
        return OldOptionTexts.slider(option, value, part, max, key -> "<" + key + ">", fps -> fps + " fps", chunks -> chunks + " chunks");
    }

    @Test
    void sliderTexts() {
        assertEquals("100%", text("SENSITIVITY", 0.5F, 0.5F, 1));
        assertEquals("<options.sensitivity.min>", text("SENSITIVITY", 0, 0, 1));
        assertEquals("<options.sensitivity.max>", text("SENSITIVITY", 1, 1, 1));
        assertEquals("<options.fov.min>", text("FOV", 70, 0.5F, 110));
        assertEquals("90", text("FOV", 90, 0.75F, 110));
        assertEquals("<options.fov.max>", text("FOV", 110, 1, 110));
        assertEquals("120 fps", text("FRAMERATE_LIMIT", 120, 0.44F, 260));
        assertEquals("<options.framerateLimit.max>", text("FRAMERATE_LIMIT", 260, 1, 260));
        assertEquals("+50%", text("GAMMA", 0.5F, 0.5F, 1));
        assertEquals("<options.gamma.min>", text("GAMMA", 0, 0, 1));
        assertEquals("12 chunks", text("RENDER_DISTANCE", 12, 0.7F, 16));
        assertEquals("55%", text("CHAT_OPACITY", 0.5F, 0.5F, 1));
        assertEquals("180px", text("CHAT_HEIGHT_FOCUSED", 1, 1, 1));
        assertEquals("320px", text("CHAT_WIDTH", 1, 1, 1));
        assertEquals("<options.off>", text("MIPMAP_LEVELS", 0, 0, 4));
        assertEquals("4", text("MIPMAP_LEVELS", 4, 1, 4));
        assertEquals("<options.off>", text("CHAT_SCALE", 0, 0, 1));
        assertEquals("50%", text("CHAT_SCALE", 0.5F, 0.5F, 1));
    }

    @Test
    void listTexts() {
        String[] keys = {"auto", "small", "normal", "large"};
        assertEquals("small", OldOptionTexts.pick(keys, 1));
        assertEquals("auto", OldOptionTexts.pick(keys, 7));
        assertEquals("auto", OldOptionTexts.pick(keys, -1));
        assertEquals("large", OldOptionTexts.scale(keys, 3, k -> k));
        assertEquals("5", OldOptionTexts.scale(keys, 5, k -> k), "a scale the old list does not have");
    }

    @Test
    void frameRatesTheModernOptionTakes() {
        assertEquals(10, OldOptions.framerate(1));
        assertEquals(60, OldOptions.framerate(60));
        assertEquals(140, OldOptions.framerate(144));
        assertEquals(260, OldOptions.framerate(1000));
    }

    @Test
    void theCountryOfALanguage() {
        assertEquals("en_US", OldOptions.withCapitals("en_us"));
        assertEquals("tlh", OldOptions.withCapitals("tlh"));
    }

    @Test
    void withoutAClientTheOldDefaultsAnswer() {
        assertEquals(120, OldOptions.get(OldOptions.Count.FRAMERATE, 120));
        assertTrue(OldOptions.get(OldOptions.Flag.CHAT_LINKS, true));
        OldOptions.set(OldOptions.Flag.CHAT_LINKS, false);
        assertTrue(OldOptions.get(OldOptions.Flag.CHAT_LINKS, true), "nothing to write to");
        assertEquals(2, OldOptions.ambientOcclusion());
        assertEquals(0.3F, OldOptions.lightMap(0.3F), "no mod wrote a brightness");
    }
}
