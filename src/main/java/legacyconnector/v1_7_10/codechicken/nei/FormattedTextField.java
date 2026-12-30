package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiTextField;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

/** A text box whose text is shown in the colours a formatter gives it, and that says in grey what to type while it is empty. */
public class FormattedTextField extends GuiTextField {
    /** Puts colour codes into a text and changes nothing else of it. */
    @FunctionalInterface
    public interface TextFormatter {
        TextFormatter DEFAULT = text -> text;

        String format(String text);
    }

    protected FontRenderer fontRenderer;
    protected String rawText = "";
    protected String formattedText = "";
    protected String placeholder = "";
    protected TextFormatter formatter = TextFormatter.DEFAULT;

    public FormattedTextField(FontRenderer font, int x, int y, int width, int height) {
        super(font, x, y, width, height);
        this.fontRenderer = font;
    }

    public void setFormatter(TextFormatter formatter) {
        this.formatter = formatter;
        rawText = null;
    }

    public TextFormatter getFormatter() {
        return formatter;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    @Override
    public void setText(String text) {
        super.setText(text == null ? null : EnumChatFormatting.getTextWithoutFormattingCodes(text));
    }

    /** Whether the text may be written. */
    protected boolean beforeWrite(String text) {
        return true;
    }

    @Override
    protected boolean mcc$accepts(String text) {
        return beforeWrite(text);
    }

    @Override
    protected String mcc$hint() {
        return placeholder;
    }

    @Override
    protected String mcc$shown(int from, int to) {
        String text = getText();
        if (!text.equals(rawText)) {
            rawText = text;
            formattedText = formatter.format(text);
            String plain = EnumChatFormatting.getTextWithoutFormattingCodes(formattedText);
            if (plain == null || !plain.equalsIgnoreCase(text)) formattedText = text; // a formatter that changed the text itself
        }
        int start = place(from);
        return colourBefore(start) + formattedText.substring(start, place(to));
    }

    /** Where the character of the plain text is in the formatted one. */
    private int place(int index) {
        int codes = 0;
        for (int i = 0; i < index; i++) {
            while (i + codes + 1 < formattedText.length() && formattedText.charAt(i + codes) == '\u00a7'
                    && "0123456789abcdefklmnorABCDEFKLMNOR".indexOf(formattedText.charAt(i + codes + 1)) >= 0) codes += 2;
        }
        return Math.min(index + codes, formattedText.length());
    }

    private String colourBefore(int at) {
        int code = formattedText.lastIndexOf('\u00a7', Math.min(at, formattedText.length() - 1));
        return code < 0 || code + 2 > formattedText.length() ? "" : formattedText.substring(code, code + 2);
    }
}
