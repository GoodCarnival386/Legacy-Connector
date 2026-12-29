package legacyconnector.v1_7_10.codechicken.lib.gui;

import java.awt.Dimension;
import java.awt.Point;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.gui.Gui;
import legacyconnector.v1_7_10.net.minecraft.client.gui.ScaledResolution;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureManager;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.input.Mouse;

/** CodeChickenLib's GUI drawing helpers (used by NEI-style recipe handlers and GUIs), over the shim's {@link Gui}. */
public class GuiDraw {
    /** A custom tooltip line: a size and a draw callback. */
    public interface ITooltipLineHandler {
        Dimension getSize();

        void draw(int x, int y);
    }

    public static class GuiHook extends Gui {
        public void setZLevel(float z) {
            this.zLevel = z;
        }

        public void incZLevel(float by) {
            this.zLevel += by;
        }

        public float getZLevel() {
            return this.zLevel;
        }

        public void drawGradientRect(int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
            super.drawGradientRect(x1, y1, x2, y2, colorTop, colorBottom);
        }
    }

    public static final GuiHook gui = new GuiHook();
    public static FontRenderer fontRenderer = FontRenderer.INSTANCE;
    public static TextureManager renderEngine = TextureManager.INSTANCE;

    private static final java.util.List<ITooltipLineHandler> TIP_LINES = new java.util.ArrayList<>();
    private static final ThreadLocal<Point> MOUSE_OVERRIDE = new ThreadLocal<>();

    public static Dimension displaySize() {
        ScaledResolution r = new ScaledResolution(Minecraft.getMinecraft(), 0, 0);
        return new Dimension(r.getScaledWidth(), r.getScaledHeight());
    }

    public static Dimension displayRes() {
        return displaySize();
    }

    public static Point getMousePosition() {
        Point mouse = MOUSE_OVERRIDE.get();
        if (mouse != null) return new Point(mouse);
        Dimension d = displaySize();
        int w = Math.max(1, Minecraft.mcc$get$displayWidth(Minecraft.getMinecraft()));
        int h = Math.max(1, Minecraft.mcc$get$displayHeight(Minecraft.getMinecraft()));
        return new Point(Mouse.getX() * d.width / w, d.height - Mouse.getY() * d.height / h - 1);
    }

    /** Supplies the mouse in a synthetic GUI's frame while running its legacy callback. */
    public static <T> T mcc$withMousePosition(Point mouse, Supplier<T> callback) {
        Point previous = MOUSE_OVERRIDE.get();
        MOUSE_OVERRIDE.set(new Point(mouse));
        try {
            return Mouse.mcc$standIn(mouse, callback); // for the GuiDraw of a real CodeChickenLib
        } finally {
            if (previous == null) MOUSE_OVERRIDE.remove();
            else MOUSE_OVERRIDE.set(previous);
        }
    }

    /** x, y, width, height (not corners, unlike {@link Gui#drawRect}). */
    /** A tooltip box with the lines at (x, y), in vanilla's tooltip style, kept inside the screen. */
    public static void drawMultilineTip(FontRenderer font, int x, int y, java.util.List<String> list) {
        drawMultilineTip(font, x, y, list, 0xF0100010, 0xF0100010, 0x505000FF, 0x5028007F);
    }

    /** With the colours of its background and border, each from the top one to the bottom one. */
    public static void drawMultilineTip(FontRenderer font, int x, int y, java.util.List<String> list, int background1, int background2, int border1, int border2) {
        if (list == null || list.isEmpty()) return;
        int w = 0, h = -2;
        for (int i = 0; i < list.size(); i++) {
            Dimension line = mcc$lineSize(font, list, i);
            w = Math.max(w, line.width);
            h += line.height;
        }
        Dimension screen = displaySize();
        if (x < 8) x = 8;
        else if (x > screen.width - w - 8) x = Math.max(8, x - 24 - w);
        y = Math.max(8, Math.min(y, screen.height - 8 - h));
        drawTooltipBox(x - 4, y - 4, w + 7, h + 7, background1, background2, border1, border2);
        for (int i = 0; i < list.size(); i++) {
            ITooltipLineHandler own = getTipLine(list.get(i));
            if (own != null) own.draw(x, y);
            else font.drawStringWithShadow(list.get(i), x, y, -1);
            y += mcc$lineSize(font, list, i).height;
        }
        org.kylebeep.legacyconnector.compat.nei.TipLines.drawn();
    }

    /** What a line of a tooltip takes: a handler's as it says, a text 10 pixels and 2 more below one that asks for a gap. */
    public static Dimension mcc$lineSize(FontRenderer font, java.util.List<String> list, int index) {
        String line = list.get(index);
        ITooltipLineHandler own = getTipLine(line);
        if (own != null) return own.getSize();
        return new Dimension(font.getStringWidth(line), line.endsWith(TOOLTIP_LINESPACE) && index + 1 < list.size() ? 12 : 10);
    }

    public static void drawMultilineTip(int x, int y, java.util.List<String> list) {
        drawMultilineTip(fontRenderer, x, y, list);
    }

    public static void drawTip(int x, int y, String text) {
        drawMultilineTip(x, y, java.util.List.of(text));
    }

    /** The background and border of a tooltip (without its text). */
    public static void drawTooltipBox(int x, int y, int w, int h) {
        drawTooltipBox(x, y, w, h, 0xF0100010, 0xF0100010, 0x505000FF, 0x5028007F);
    }

    public static void drawTooltipBox(int x, int y, int w, int h, int bg, int bg2, int top, int bottom) {
        drawGradientRect(x + 1, y, w - 1, 1, bg, bg);
        drawGradientRect(x + 1, y + h, w - 1, 1, bg2, bg2);
        drawGradientRect(x + 1, y + 1, w - 1, h - 1, bg, bg2);
        drawGradientRect(x, y + 1, 1, h - 1, bg, bg2);
        drawGradientRect(x + w, y + 1, 1, h - 1, bg, bg2);
        drawGradientRect(x + 1, y + 2, 1, h - 3, top, bottom);
        drawGradientRect(x + w - 1, y + 2, 1, h - 3, top, bottom);
        drawGradientRect(x + 1, y + 1, w - 1, 1, top, top);
        drawGradientRect(x + 1, y + h - 1, w - 1, 1, bottom, bottom);
    }

    public static void drawRect(int x, int y, int w, int h, int colour) {
        Gui.drawRect(x, y, x + w, y + h, colour);
    }

    public static void drawGradientRect(int x, int y, int w, int h, int colour1, int colour2) {
        gui.drawGradientRect(x, y, x + w, y + h, colour1, colour2);
    }

    public static void drawString(String text, int x, int y, int colour, boolean shadow) {
        fontRenderer.drawString(text, x, y, colour, shadow);
    }

    public static void drawString(String text, int x, int y, int colour) {
        drawString(text, x, y, colour, true);
    }

    public static void drawStringC(String text, int x, int y, int w, int h, int colour, boolean shadow) {
        drawString(text, x + (w - getStringWidth(text)) / 2, y + (h - 8) / 2, colour, shadow);
    }

    public static void drawStringC(String text, int x, int y, int w, int h, int colour) {
        drawStringC(text, x, y, w, h, colour, true);
    }

    public static void drawStringC(String text, int x, int y, int colour, boolean shadow) {
        drawString(text, x - getStringWidth(text) / 2, y, colour, shadow);
    }

    public static void drawStringC(String text, int x, int y, int colour) {
        drawStringC(text, x, y, colour, true);
    }

    public static void drawStringR(String text, int x, int y, int colour, boolean shadow) {
        drawString(text, x - getStringWidth(text), y, colour, shadow);
    }

    public static void drawStringR(String text, int x, int y, int colour) {
        drawStringR(text, x, y, colour, true);
    }

    public static int getStringWidth(String text) {
        return fontRenderer.getStringWidth(text);
    }

    public static void changeTexture(String texture) {
        renderEngine.bindTexture(new ResourceLocation(texture));
    }

    public static void changeTexture(ResourceLocation texture) {
        renderEngine.bindTexture(texture);
    }

    public static void drawTexturedModalRect(int x, int y, int tx, int ty, int w, int h) {
        gui.drawTexturedModalRect(x, y, tx, ty, w, h);
    }

    public static int getTipLineId(ITooltipLineHandler handler) {
        int i = TIP_LINES.indexOf(handler);
        if (i < 0) {
            TIP_LINES.add(handler);
            i = TIP_LINES.size() - 1;
        }
        return i;
    }

    /** The end of a line with a gap below it. */
    public static final String TOOLTIP_LINESPACE = "\u00a7h";
    /** The start of a line that a handler draws; its number follows. */
    public static final String TOOLTIP_HANDLER = "\u00a7x";

    /** The handler a line of a tooltip names, null for a text. */
    public static ITooltipLineHandler getTipLine(String line) {
        return org.kylebeep.legacyconnector.compat.nei.TipLines.handler(line);
    }

    public static void mcc$clearTipLines() {
        TIP_LINES.clear();
    }

    public static ITooltipLineHandler getTipLine(int id) {
        return id >= 0 && id < TIP_LINES.size() ? TIP_LINES.get(id) : null;
    }
}
