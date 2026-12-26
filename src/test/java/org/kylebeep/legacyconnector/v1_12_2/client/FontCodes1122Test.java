package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer;
import org.junit.jupiter.api.Test;

/** 1.12.2's font renderer: formatting codes take no width when a text is cut, and an italic character goes to the modern font as one. */
class FontCodes1122Test {
    private static final FontRenderer TEN = new FontRenderer() {
        @Override
        public int getCharWidth(char c) {
            return c == 167 ? -1 : 10;
        }
    };

    @Test
    void codesTakeNoWidth() {
        assertEquals("\u00a7ca\u00a7ob", TEN.trimStringToWidth("\u00a7ca\u00a7obcd", 20));
        assertEquals("\u00a7ca", TEN.trimStringToWidth("\u00a7cabcd", 19));
        assertEquals("cd", TEN.trimStringToWidth("\u00a7cabcd", 20, true));
    }

    @Test
    void boldIsOneWiderPerCharacterUntilReset() {
        assertEquals("\u00a7la", TEN.trimStringToWidth("\u00a7labc", 21));
        assertEquals("\u00a7la\u00a7rb", TEN.trimStringToWidth("\u00a7la\u00a7rbc", 21));
    }

    @Test
    void italicIsAskedOfTheModernFont() {
        assertEquals("\u00a7ox", FontRenderer.mcc$slanted('x', true));
        assertEquals("x", FontRenderer.mcc$slanted('x', false));
    }
}
