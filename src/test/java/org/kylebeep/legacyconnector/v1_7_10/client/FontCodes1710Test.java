package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.7.10 mod's own font renderer: formatting codes take no width when a text is cut, and an italic character is drawn as one. */
class FontCodes1710Test {
    /** Every character is ten wide; notes what is drawn, an italic one with an i. */
    private static final class Ten extends FontRenderer {
        final List<String> drawn = new ArrayList<>();

        Ten() throws ReflectiveOperationException {
            // the constructor for a mod's sheet reads the game's resources: the plain one, told that it has a sheet, already read
            for (String name : new String[] {"mcc$bitmap", "mcc$fontLoaded"}) {
                var field = FontRenderer.class.getDeclaredField(name);
                field.setAccessible(true);
                field.setBoolean(this, true);
            }
        }

        @Override
        public int getCharWidth(char c) {
            return c == 167 ? -1 : 10;
        }

        @Override
        public float renderDefaultChar(int index, boolean italic) {
            drawn.add((char) index + (italic ? "i" : ""));
            return 10;
        }

        @Override
        public void setColor(float r, float g, float b, float a) {}

        @Override
        public void doDraw(float advance) {
            posX += advance;
        }

        int draw(String text) {
            return renderString(text, 0, 0, 0xFFFFFF, false);
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void codesTakeNoWidth() throws ReflectiveOperationException {
        var font = new Ten();
        assertEquals("abc", font.trimStringToWidth("abcdef", 30));
        assertEquals("\u00a7ca\u00a7ob", font.trimStringToWidth("\u00a7ca\u00a7obcd", 20));
        assertEquals("def", font.trimStringToWidth("abcdef", 30, true));
        assertEquals(30, font.getStringWidth("\u00a7ca\u00a7obc"));
    }

    @Test
    void boldIsOneWiderPerCharacterUntilReset() throws ReflectiveOperationException {
        var font = new Ten();
        assertEquals("\u00a7la", font.trimStringToWidth("\u00a7labc", 21));
        assertEquals("\u00a7lab", font.trimStringToWidth("\u00a7labc", 22));
        assertEquals("\u00a7la\u00a7rb", font.trimStringToWidth("\u00a7la\u00a7rbc", 21));
    }

    @Test
    void italicCharactersSlant() throws ReflectiveOperationException {
        var font = new Ten();
        assertEquals(30, font.draw("a\u00a7ob\u00a7rc"));
        assertEquals(List.of("a", "bi", "c"), font.drawn);
    }
}
