package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** Text of 1.13.2 to 1.15.2 mods is cut and wrapped with its formatting codes, as read from 1.15.2's bytecode. Every character is ten wide here. */
class Wrap1152Test {
    private static String cut(String text, int width, boolean reverse) {
        return Wrap1152.substrByWidth(c -> 10, text, width, reverse);
    }

    private static List<String> split(String text, int width) {
        return Wrap1152.split(c -> 10, text, width);
    }

    private static int width(String text) {
        return ChatFormatting.stripFormatting(text).length() * 10;
    }

    private static List<Component> wrap(Component text, int width, boolean trim) {
        return Wrap1152.wrapComponents(c -> 10, Wrap1152Test::width, text, width, trim, false);
    }

    private static List<String> strings(List<Component> lines) {
        return lines.stream().map(Component::getString).toList();
    }

    @Test
    void aFormattingCodeTakesNoWidth() {
        assertEquals("abc", cut("abcdef", 30, false));
        assertEquals("\u00a7cabc", cut("\u00a7cabcdef", 30, false));
        assertEquals("\u00a7lab", cut("\u00a7labcdef", 30, false)); // bold is one wider
        assertEquals("\u00a7la\u00a7rbc", cut("\u00a7la\u00a7rbcdef", 31, false));
        assertEquals("def", cut("abcdef", 30, true));
    }

    @Test
    void everyLineBeginsWithTheCodesInForce() {
        assertEquals(List.of("\u00a7cone", "\u00a7ctwo"), split("\u00a7cone two", 50));
        assertEquals(List.of("\u00a7c\u00a7oone", "\u00a7c\u00a7otwo"), split("\u00a7c\u00a7oone two", 50));
        assertEquals(List.of("\u00a7cone\u00a7r", "two"), split("\u00a7cone\u00a7r two", 50));
        assertEquals(List.of("a", "", "b"), split("a\n\nb\n", 50));
    }

    @Test
    void aLongWordIsCutAndALineHoldsAtLeastOneCharacter() {
        assertEquals(List.of("abcde", "fg"), split("abcdefg", 50));
        assertEquals(List.of("a", "b"), split("ab", 5));
        assertEquals(3, Wrap1152.indexAtWidth(c -> 10, "one two", 50));
    }

    @Test
    void componentsKeepTheirStyleOnEveryLine() {
        var click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/help");
        Component text = Component.literal("x ").append(Component.literal("one two").withStyle(s -> s.withColor(ChatFormatting.RED).withClickEvent(click)));
        var lines = wrap(text, 50, true);
        assertEquals(List.of("x one", "two"), strings(lines));
        assertSame(click, lines.get(1).getSiblings().get(0).getStyle().getClickEvent());
        assertEquals(List.of("x one", " two"), strings(wrap(text, 50, false)));
    }

    @Test
    void componentLineEndsCountAndANarrowWidthEnds() {
        assertEquals(List.of("a", "b", ""), strings(wrap(Component.literal("a\nb\n"), 50, true)));
        assertEquals(List.of("one", "two", "z"), strings(wrap(Component.literal("one two\nz"), 50, true)));
        assertEquals(List.of("ab", ""), strings(wrap(Component.literal("ab"), 5, true)));
    }
}
