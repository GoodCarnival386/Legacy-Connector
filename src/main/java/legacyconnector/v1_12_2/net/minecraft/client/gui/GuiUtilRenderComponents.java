package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;

/** Wraps chat components to a width as 1.12.2's chat and book did, keeping their styles. */
public class GuiUtilRenderComponents {
    /** The text without colour codes when the player turned chat colours off (unless colours are forced). */
    public static String removeTextColorsIfConfigured(String text, boolean forceTextColor) {
        boolean colors = net.minecraft.client.Minecraft.getInstance().options.chatColors().get();
        return !forceTextColor && !colors ? legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.getTextWithoutFormattingCodes(text) : text;
    }

    /**
     * The component split into lines no wider than {@code maxTextLenght} pixels of the given font, broken at spaces and line ends. Every part keeps its own
     * style (and its click and hover events) and has its formatting codes in its text. {@code trimSpace} leaves out the space a line was broken at,
     * {@code forceTextColor} keeps the colours of a player who turned them off for the chat.
     */
    public static List<ITextComponent> splitText(ITextComponent textComponent, int maxTextLenght, FontRenderer fontRendererIn, boolean trimSpace,
            boolean forceTextColor) {
        int used = 0;
        ITextComponent line = new TextComponentString("");
        List<ITextComponent> lines = new ArrayList<>();
        List<ITextComponent> parts = new ArrayList<>();
        for (ITextComponent part : textComponent) parts.add(part);
        for (int i = 0; i < parts.size(); i++) {
            ITextComponent part = parts.get(i);
            String text = part.getUnformattedComponentText();
            boolean ends = false;
            boolean alone = false;
            int newline = text.indexOf('\n');
            if (newline >= 0) {
                parts.add(i + 1, mcc$piece(text.substring(newline + 1), part));
                text = text.substring(0, newline + 1);
                ends = true;
            }
            String formatted = removeTextColorsIfConfigured(part.getStyle().getFormattingCode() + text, forceTextColor);
            String shown = formatted.endsWith("\n") ? formatted.substring(0, formatted.length() - 1) : formatted;
            int width = fontRendererIn.getStringWidth(shown);
            ITextComponent piece = mcc$piece(shown, part);
            if (used + width > maxTextLenght) {
                String head = fontRendererIn.trimStringToWidth(formatted, maxTextLenght - used, false);
                String rest = head.length() < formatted.length() ? formatted.substring(head.length()) : null;
                if (rest != null && !rest.isEmpty()) {
                    int space = head.lastIndexOf(' ');
                    if (space >= 0 && fontRendererIn.getStringWidth(formatted.substring(0, space)) > 0) {
                        head = formatted.substring(0, space);
                        rest = formatted.substring(trimSpace ? space + 1 : space);
                    } else if (used > 0 && !formatted.contains(" ")) {
                        head = "";
                        rest = formatted;
                    }
                    // not one character fits a line of its own: 1.12.2 went on for ever here
                    if (used == 0 && FontRenderer.getFormatFromString(head).length() >= head.length()) {
                        head = shown;
                        alone = true;
                    } else {
                        parts.add(i + 1, mcc$piece(FontRenderer.getFormatFromString(head) + rest, part));
                    }
                }
                width = fontRendererIn.getStringWidth(head);
                piece = mcc$piece(head, part);
                ends = true;
            }
            if (alone || used + width <= maxTextLenght) {
                used += width;
                line.appendSibling(piece);
            } else {
                ends = true;
            }
            if (ends) {
                lines.add(line);
                used = 0;
                line = new TextComponentString("");
            }
        }
        lines.add(line);
        return lines;
    }

    private static ITextComponent mcc$piece(String text, ITextComponent like) {
        return new TextComponentString(text).setStyle(like.getStyle().createShallowCopy());
    }
}
