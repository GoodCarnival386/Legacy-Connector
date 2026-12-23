package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PrivateUseColorsTest {
    private static String triple(int r, int g, int b) {
        return "" + (char) (0xE700 + r) + (char) (0xE700 + g) + (char) (0xE700 + b);
    }

    @Test
    void tripleBecomesAColourAndLeavesNoBoxes() {
        String text = triple(255, 128, 0) + "Holy";
        assertTrue(PrivateUseColors.has(text));
        var c = PrivateUseColors.decode(text);
        assertEquals("Holy", c.getString());
        assertEquals(0xFF8000, c.getSiblings().get(0).getStyle().getColor().getValue());
    }

    @Test
    void aTripleTakenApartHasNoWidth() {
        String text = triple(255, 128, 0) + "Copper";
        assertEquals("Copper", PrivateUseColors.strip(text));
        assertFalse(PrivateUseColors.has(text.substring(0, 1)));
        assertEquals("\u00a70", PrivateUseColors.strip("\u00a70" + text.charAt(1)), "a book measures a formatting code and one character");
        assertEquals(0, new legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer().getCharWidth(text.charAt(2)));
    }

    @Test
    void sectionCodesStillWorkAndPlainTextIsUntouched() {
        assertFalse(PrivateUseColors.has("plain \u00a7a text"));
        assertEquals("a b", PrivateUseColors.decode("a \u00a7cb").getString());
    }
}
