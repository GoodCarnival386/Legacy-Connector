package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Cutting and wrapping of text as Minecraft 1.13.2 to 1.15.2 did it. Text was a string with formatting codes: a code took no width when a text was cut to a
 * width, and a wrapped line began with the codes in force where it was broken. 1.16 moved both to styles: its {@code plainSubstrByWidth} counts the codes as
 * characters, and the style of a line it breaks is beside the line's text, not in it. Ported from 1.15.2's {@code Font} and {@code ComponentRenderUtils};
 * the widths are arguments so that nothing here needs a font.
 */
public final class Wrap1152 {
    private Wrap1152() {}

    /** {@code substrByWidth}: as much of the text as fits, from its start or ({@code reverse}) its end. A bold character is one wider. */
    public static String substrByWidth(ToDoubleFunction<String> charWidth, String text, int width, boolean reverse) {
        StringBuilder out = new StringBuilder();
        float used = 0;
        boolean code = false;
        boolean bold = false;
        for (int i = reverse ? text.length() - 1 : 0; i >= 0 && i < text.length() && used < width; i += reverse ? -1 : 1) {
            char c = text.charAt(i);
            if (code) {
                code = false;
                bold = bold(c, bold);
            } else if (c == ChatFormatting.PREFIX_CODE) {
                code = true;
            } else {
                used += (float) charWidth.applyAsDouble(String.valueOf(c)) + (bold ? 1 : 0);
            }
            if (used > width) break;
            if (reverse) out.insert(0, c);
            else out.append(c);
        }
        return out.toString();
    }

    /** {@code indexAtWidth}: where a line of this width ends, at its last space when it has one. */
    public static int indexAtWidth(ToDoubleFunction<String> charWidth, String text, int width) {
        int max = Math.max(1, width);
        int length = text.length();
        float used = 0;
        int i = 0;
        int space = -1;
        boolean bold = false;
        boolean first = true;
        for (; i < length; i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                space = i;
                break;
            }
            if (c == ChatFormatting.PREFIX_CODE) {
                if (i < length - 1) bold = bold(text.charAt(++i), bold);
            } else {
                if (c == ' ') space = i;
                if (used != 0) first = false;
                used += (float) charWidth.applyAsDouble(String.valueOf(c)) + (bold ? 1 : 0);
            }
            if (used > max) {
                if (first) i++; // a line holds at least one character
                break;
            }
        }
        return i != length && space != -1 && space < i ? space : i;
    }

    /** {@code insertLineBreaks}: the text with a line end where it is broken, every line beginning with the codes in force there. */
    public static String insertLineBreaks(ToDoubleFunction<String> charWidth, String text, int width) {
        StringBuilder out = new StringBuilder();
        String rest = text;
        while (!rest.isEmpty()) {
            int end = indexAtWidth(charWidth, rest, width);
            if (rest.length() <= end) return out.append(rest).toString();
            String line = rest.substring(0, end);
            char at = rest.charAt(end);
            rest = lastColors(line) + rest.substring(at == ' ' || at == '\n' ? end + 1 : end);
            out.append(line).append('\n');
        }
        return out.toString();
    }

    /** {@code split}: the lines of {@link #insertLineBreaks}; empty ones at the end are left out, as {@code String.split} does. */
    public static List<String> split(ToDoubleFunction<String> charWidth, String text, int width) {
        return java.util.Arrays.asList(insertLineBreaks(charWidth, text, width).split("\n"));
    }

    /** {@code ChatFormatting.getLastColors}: the codes in force at the end of the text. */
    public static String lastColors(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = text.indexOf(ChatFormatting.PREFIX_CODE); i != -1 && i < text.length() - 1; i = text.indexOf(ChatFormatting.PREFIX_CODE, i + 1)) {
            ChatFormatting format = ChatFormatting.getByCode(text.charAt(i + 1));
            if (format == null) continue;
            if (!format.isFormat()) out.setLength(0); // a colour or the reset ends the formats before it
            if (format != ChatFormatting.RESET) out.append(format);
        }
        return out.toString();
    }

    private static boolean bold(char code, boolean bold) {
        ChatFormatting format = ChatFormatting.getByCode(code);
        if (format == ChatFormatting.BOLD) return true;
        return bold && (format == null || format.isFormat());
    }

    /**
     * {@code ComponentRenderUtils.wrapComponents}: the component in lines no wider than {@code width}, every part keeping its style and clicks.
     * {@code trimSpace} leaves out the space a line is broken at, without it the next line begins with that space; {@code strip} takes the
     * codes out of the text (a player who turned chat colours off).
     */
    public static List<Component> wrapComponents(ToDoubleFunction<String> charWidth, ToIntFunction<String> textWidth, Component text, int width,
            boolean trimSpace, boolean strip) {
        List<Part> parts = new ArrayList<>();
        text.visit((style, content) -> {
            parts.add(new Part(style, content));
            return Optional.empty();
        }, Style.EMPTY);
        List<Component> lines = new ArrayList<>();
        MutableComponent line = Component.empty();
        int used = 0;
        for (int i = 0; i < parts.size(); i++) {
            Style style = parts.get(i).style;
            String content = parts.get(i).text;
            boolean ends = false;
            int newline = content.indexOf('\n');
            if (newline >= 0) {
                parts.add(i + 1, new Part(style, content.substring(newline + 1)));
                content = content.substring(0, newline + 1);
                ends = true;
            }
            if (strip) content = ChatFormatting.stripFormatting(content);
            String shown = content.endsWith("\n") ? content.substring(0, content.length() - 1) : content;
            if (used + textWidth.applyAsInt(shown) > width) {
                String head = substrByWidth(charWidth, content, width - used, false);
                String rest = content.substring(head.length());
                if (!rest.isEmpty()) {
                    int space = rest.charAt(0) == ' ' ? head.length() : head.lastIndexOf(' ');
                    if (space >= 0 && textWidth.applyAsInt(content.substring(0, space)) > 0) {
                        head = content.substring(0, space);
                        rest = content.substring(trimSpace ? space + 1 : space);
                    } else if (used > 0 && !content.contains(" ")) {
                        head = "";
                        rest = content;
                    }
                    // not one character fits a line of its own: 1.15 went on for ever here
                    if (used == 0 && textWidth.applyAsInt(head) == 0) head = shown;
                    else parts.add(i + 1, new Part(style, lastColors(head) + rest));
                }
                shown = head;
                ends = true;
            }
            if (!shown.isEmpty()) line.append(Component.literal(shown).withStyle(style));
            used += textWidth.applyAsInt(shown);
            if (ends) {
                lines.add(line);
                line = Component.empty();
                used = 0;
            }
        }
        lines.add(line);
        return lines;
    }

    private record Part(Style style, String text) {}
}
