package legacyconnector.vb1_7_3.net.minecraft.client.font;

import org.kylebeep.legacyconnector.vb1_7_3.GuiDrawB173;
import org.kylebeep.legacyconnector.vb1_7_3.RendererContextB173;

/** Beta 1.7.3 {@code FontRenderer}: drawn with the modern font ({@link GuiDrawB173}); § formatting codes still apply. */
public class TextRenderer {
    public int boundTexture;

    protected TextRenderer() {}

    private static final TextRenderer INSTANCE = new TextRenderer();

    public static TextRenderer mcc$instance() {
        return INSTANCE;
    }

    public void drawWithShadow(String text, int x, int y, int color) {
        draw(text,x,y,color,true);
    }

    public void draw(String text, int x, int y, int color) {
        draw(text,x,y,color,false);
    }

    public void draw(String text, int x, int y, int color, boolean shadow) {
        if(RendererContextB173.active())RendererContextB173.text(text,x,y,color,shadow);else GuiDrawB173.text(text, x, y, color, shadow);
    }

    public int getWidth(String text) {
        return RendererContextB173.active()?RendererContextB173.width(text):GuiDrawB173.width(text);
    }

    /** MCP {@code drawSplitString}: word-wrapped at {@code width}, a word wider than that is cut. */
    public void drawSplit(String text, int x, int y, int width, int color) {
        for (String part : text.split("\n")) {
            int line = y;
            for (String s : wrap(part, width)) {
                draw(s, x, line, color);
                line += 8;
            }
            y += Math.max(8, line - y);
        }
    }

    /** The height {@link #drawSplit} takes; an empty line is one line high. */
    public int splitAndGetHeight(String text, int width) {
        int height = 0;
        for (String part : text.split("\n")) height += Math.max(8, wrap(part, width).size() * 8);
        return Math.max(8, height);
    }

    /** One paragraph's lines as Beta broke them: each word with the space behind it, blank lines left out. */
    private java.util.List<String> wrap(String text, int width) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        String[] words = text.split(" ");
        for (int next = 0; next < words.length;) {
            String line = words[next++] + " ";
            while (next < words.length && getWidth(line + words[next]) < width) line += words[next++] + " ";
            while (getWidth(line) > width) {
                int cut = 0;
                while (cut < line.length() && getWidth(line.substring(0, cut + 1)) <= width) cut++;
                if (cut == 0) cut = 1; // narrower than a character: Beta never came back from this
                if (!line.substring(0, cut).isBlank()) lines.add(line.substring(0, cut));
                line = line.substring(cut);
            }
            if (!line.isBlank()) lines.add(line);
        }
        return lines;
    }
}
