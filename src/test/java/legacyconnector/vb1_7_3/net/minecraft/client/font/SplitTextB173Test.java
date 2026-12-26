package legacyconnector.vb1_7_3.net.minecraft.client.font;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Beta's {@code drawSplitString}, as read from its bytecode. */
class SplitTextB173Test {
    /** Every character is ten wide, a formatting code nothing. */
    private static final class Ten extends TextRenderer {
        final List<String> drawn = new ArrayList<>();

        @Override
        public int getWidth(String text) {
            int width = 0;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == 167) i++;
                else width += 10;
            }
            return width;
        }

        @Override
        public void draw(String text, int x, int y, int color) {
            drawn.add(y + ":" + text);
        }
    }

    private static List<String> drawn(String text, int width) {
        var font = new Ten();
        font.drawSplit(text, 0, 0, width, 0);
        return font.drawn;
    }

    @Test
    void wordsStayTogether() {
        assertEquals(List.of("0:one two ", "8:three "), drawn("one two three", 80));
        assertEquals(16, new Ten().splitAndGetHeight("one two three", 80));
    }

    @Test
    void aWordTooLongIsCut() {
        assertEquals(List.of("0:abcde", "8:fgh "), drawn("abcdefgh", 50));
        assertEquals(16, new Ten().splitAndGetHeight("abcdefgh", 50));
    }

    @Test
    void anEmptyLineIsOneLineHigh() {
        assertEquals(List.of("0:a ", "16:b "), drawn("a\n\nb", 50));
        assertEquals(24, new Ten().splitAndGetHeight("a\n\nb", 50));
        assertEquals(8, new Ten().splitAndGetHeight("", 50));
    }

    @Test
    void codesTakeNoWidth() {
        assertEquals(List.of("0:\u00a7cone \u00a7atwo "), drawn("\u00a7cone \u00a7atwo", 80));
    }

    @Test
    void aWidthLessThanACharacterEnds() {
        assertEquals(List.of("0:a", "8:b"), drawn("ab", 5));
    }
}
