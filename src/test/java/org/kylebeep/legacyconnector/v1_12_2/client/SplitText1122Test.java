package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiUtilRenderComponents;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import legacyconnector.v1_12_2.net.minecraft.util.text.event.ClickEvent;
import org.junit.jupiter.api.Test;

/** {@code GuiUtilRenderComponents.splitText} breaks lines by the font it is given, as read from 1.12.2's bytecode (chat colours forced, the options need a game). */
class SplitText1122Test {
    /** Every character is ten wide, every formatting code nothing. */
    private static final FontRenderer TEN = new FontRenderer() {
        @Override
        public int getCharWidth(char c) {
            return c == 167 ? -1 : 10;
        }

        @Override
        public int getStringWidth(String text) {
            int width = 0;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == 167) i++;
                else width += 10;
            }
            return width;
        }

        @Override
        public String trimStringToWidth(String text, int width, boolean reverse) {
            int used = 0, i = 0;
            for (; i < text.length(); i++) {
                if (text.charAt(i) == 167) i++;
                else if ((used += 10) > width) break;
            }
            return text.substring(0, Math.min(i, text.length()));
        }
    };

    private static List<String> lines(ITextComponent text, int width, boolean trim) {
        var out = new ArrayList<String>();
        for (var line : GuiUtilRenderComponents.splitText(text, width, TEN, trim, true)) out.add(line.getUnformattedText());
        return out;
    }

    @Test
    void aLineIsBrokenAtTheLastSpaceThatFits() {
        assertEquals(List.of("one", "two"), lines(new TextComponentString("one two"), 50, true));
        assertEquals(List.of("one", " two"), lines(new TextComponentString("one two"), 50, false));
        assertEquals(List.of("one two"), lines(new TextComponentString("one two"), 70, true));
    }

    @Test
    void aWordTooLongForALineIsCutAndLineEndsCount() {
        assertEquals(List.of("abcde", "fg"), lines(new TextComponentString("abcdefg"), 50, true));
        assertEquals(List.of("a", "b", ""), lines(new TextComponentString("a\nb\n"), 50, true));
    }

    @Test
    void aPartKeepsItsColourAndItsClickOnEveryLine() {
        var click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/help");
        ITextComponent text = new TextComponentString("x ");
        ITextComponent red = new TextComponentString("one two");
        red.getStyle().setColor(TextFormatting.RED).setClickEvent(click);
        text.appendSibling(red);
        var lines = GuiUtilRenderComponents.splitText(text, 50, TEN, true, true);
        assertEquals(2, lines.size());
        assertEquals("x \u00a7cone", lines.get(0).getUnformattedText());
        assertEquals("\u00a7c\u00a7c two", lines.get(1).getUnformattedText());
        assertSame(click, lines.get(0).getSiblings().get(1).getStyle().getClickEvent());
        assertSame(click, lines.get(1).getSiblings().get(0).getStyle().getClickEvent());
    }

    @Test
    void aWidthLessThanACharacterEnds() {
        assertEquals(List.of("ab", ""), lines(new TextComponentString("ab"), 5, true));
    }
}
