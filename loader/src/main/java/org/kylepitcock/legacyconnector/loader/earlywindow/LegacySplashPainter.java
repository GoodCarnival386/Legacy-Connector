package org.kylepitcock.legacyconnector.loader.earlywindow;

import java.util.List;
import net.neoforged.fml.earlydisplay.ElementShader;
import net.neoforged.fml.earlydisplay.QuadHelper;
import net.neoforged.fml.earlydisplay.RenderElement;
import net.neoforged.fml.earlydisplay.SimpleBufferBuilder;
import net.neoforged.fml.earlydisplay.SimpleFont;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.fml.loading.progress.StartupNotificationManager;
import org.lwjgl.opengl.GL32C;

/**
 * Paints the Forge loading screen of 1.7.10 / 1.12.2 into FML's early window, every frame on its render thread: a white page, the
 * Mojang logo in red, the memory bar (1.12.2), then the loading bars with "title - message" above them and step/steps in them.
 * Colours and layout are Forge 1.12.2's SplashProgress (its {@code splash.properties} defaults; a 640x480 page centred in the window, the
 * memory bar at (120, 20), loading bars from (120, 310) 55 apart, 400x20 with a 398x18 inside), in the window's scale.
 */
public final class LegacySplashPainter {
    private static final int BACKGROUND = 0xFFFFFF;
    private static final int FONT = 0x000000;
    private static final int BAR_BORDER = 0xC0C0C0;
    private static final int BAR = 0xCB3D35;
    private static final int BAR_BACKGROUND = 0xFFFFFF;
    private static final int LOGO = 0xEF323D;
    private static final int MEMORY_GOOD = 0x78CB34;
    private static final int MEMORY_WARN = 0xE6E84A;
    private static final int MEMORY_LOW = 0xE42F2F;
    /** A texture unit none of FML's elements use. */
    private static final int FONT_UNIT = 8;

    private static volatile int mojangTexture;
    private static volatile String title = "";
    private static SimpleFont font;
    private static int fontScale;
    private static SimpleBufferBuilder buffer;
    private static boolean broken;

    private LegacySplashPainter() {}

    static void versions(String mc, String forge) {
        title = "Minecraft " + mc + (forge == null || forge.isEmpty() ? "" : " - NeoForge " + forge) + " - Legacy Connector";
    }

    static void mojangTexture(int id) {
        mojangTexture = id;
    }

    static void close() {
        // FML frees the GL objects with its context; nothing of ours outlives it
        font = null;
        buffer = null;
    }

    /** Called by the generated element: paints the frame; true keeps the element. */
    public static boolean paint(RenderElement.DisplayContext ctx, int frame) {
        if (broken) return true;
        try {
            paint0(ctx, frame);
        } catch (RuntimeException | LinkageError e) {
            broken = true; // a white page is better than a crash loop; FML logs nothing for elements
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/EarlyWindow").warn("Legacy loading screen stopped drawing", e);
        }
        return true;
    }

    private static void paint0(RenderElement.DisplayContext ctx, int frame) {
        int w = ctx.scaledWidth(), h = ctx.scaledHeight(), s = Math.max(1, ctx.scale());
        if (buffer == null) buffer = new SimpleBufferBuilder(1 << 16);
        if (font == null || fontScale != s) {
            font = new SimpleFont("Monocraft.ttf", s, 200000, FONT_UNIT);
            fontScale = s;
        }
        ElementShader shader = ctx.elementShader();

        // Forge 1.12.2's SplashProgress lays its screen out on a 640x480 page centred in the window, one unit a pixel; here one unit is
        // the window's scale, and the page shrinks to fit a smaller window
        int u = s;
        while (u > 1 && (640 * u > w || 480 * u > h)) u--;
        final int unit = u;
        int ox = (w - 640 * unit) / 2, oy = (h - 480 * unit) / 2;

        // the page
        bars(shader, b -> rect(b, 0, 0, w, h, BACKGROUND));

        // Mojang logo where Forge drew mojang.png (a 512 square around the page centre, its logo in the middle): the two halves of the
        // game's mojangstudios texture side by side, as FML draws it, in the old red
        int logoW = 512 * unit, logoH = 128 * unit;
        int logoX = ox + 64 * unit, logoY = oy + 140 * unit;
        int tex = mojangTexture;
        if (tex > 0) {
            shader.updateTextureUniform(0);
            shader.updateRenderTypeUniform(ElementShader.RenderType.TEXTURE);
            GL32C.glActiveTexture(GL32C.GL_TEXTURE0);
            GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, tex);
            buffer.begin(SimpleBufferBuilder.Format.POS_TEX_COLOR, SimpleBufferBuilder.Mode.QUADS);
            int half = logoW / 2;
            QuadHelper.loadQuad(buffer, logoX, logoX + half, logoY, logoY + logoH, 0, 1, 0, 0.5F, abgr(LOGO));
            QuadHelper.loadQuad(buffer, logoX + half, logoX + logoW, logoY, logoY + logoH, 0, 1, 0.5F, 1, abgr(LOGO));
            buffer.draw();
        } else {
            text(shader, centered("MOJANG", w / 2), logoY + logoH / 3, "MOJANG", LOGO);
        }

        // memory bar at (120, 20): "Memory Used / Total", a 2 wide marker at the memory the heap has taken, the fill to the memory in use;
        // green, yellow past 75 %, red past 85 %
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory(), total = rt.totalMemory(), used = total - rt.freeMemory();
        float share = max <= 0 ? 0 : Math.min(1F, used / (float) max);
        float taken = max <= 0 ? 0 : Math.min(1F, total / (float) max);
        int memColour = share < 0.75F ? MEMORY_GOOD : share < 0.85F ? MEMORY_WARN : MEMORY_LOW;
        String mem = mb(used) + " / " + mb(max);
        drawBar(shader, ox + 120 * unit, oy + 20 * unit, unit, share, taken, "Memory Used / Total", mem, memColour, frame);

        // the loading bars at (120, 310), 55 apart: Forge showed the first, the second and the last of its bar stack
        List<ProgressMeter> meters = StartupNotificationManager.getCurrentProgress();
        List<ProgressMeter> shown = meters.size() <= 3 ? meters : List.of(meters.get(0), meters.get(1), meters.get(meters.size() - 1));
        int y = oy + 310 * unit;
        for (ProgressMeter m : shown) {
            String label = m.label() == null ? "" : m.label().getText();
            String head = label == null || label.isEmpty() || label.equals(m.name()) ? m.name() : m.name() + " - " + label;
            int steps = m.steps();
            float progress = steps <= 0 ? -1 : Math.min(1F, m.current() / (float) steps);
            String count = steps <= 0 ? null : m.current() + "/" + steps;
            drawBar(shader, ox + 120 * unit, y, unit, progress, -1, head, count, BAR, frame);
            y += 55 * unit;
        }

        if (!title.isEmpty()) text(shader, 6 * s, h - 22 * s, title, 0x808080);
    }

    private static String mb(long bytes) {
        return String.format(java.util.Locale.ROOT, "%4d MB", bytes >> 20);
    }

    /**
     * Forge's bar: the text (twice the 8 px font) at the top, the 400x20 border 20 below, its 398x18 inside, the fill, the text centred in
     * the bar. Progress below 0 is an indeterminate bar (a sliding block, which Forge had no use for); {@code marker} at or above 0 draws
     * the memory bar's 2 wide marker there.
     */
    private static void drawBar(ElementShader shader, int x, int y, int unit, float progress, float marker, String head, String inBar, int colour, int frame) {
        text(shader, x, y, head, FONT);
        int bx = x, by = y + 20 * unit, w = 400 * unit, h = 20 * unit;
        int ix = bx + unit, iy = by + unit, inner = 398 * unit, ih = 18 * unit;
        bars(shader, b -> {
            rect(b, bx, by, w, h, BAR_BORDER);
            rect(b, ix, iy, inner, ih, BAR_BACKGROUND);
            if (marker >= 0) rect(b, ix + Math.max(0, Math.round(inner * marker) - 2 * unit), iy, 2 * unit, ih, colour);
            if (progress >= 0) {
                rect(b, ix, iy, Math.round(inner * progress), ih, colour);
            } else {
                int block = inner / 5, travel = inner - block;
                int pos = (int) Math.abs(((frame * 3L) % (2L * Math.max(1, travel))) - travel);
                rect(b, ix + pos, iy, block, ih, colour);
            }
        });
        if (inBar != null) text(shader, ix + (inner - font.stringWidth(inBar)) / 2, iy + unit, inBar, FONT);
    }

    private static int centered(String s, int cx) {
        return cx - font.stringWidth(s) / 2;
    }

    private interface Quads {
        void add(SimpleBufferBuilder b);
    }

    private static void bars(ElementShader shader, Quads quads) {
        shader.updateRenderTypeUniform(ElementShader.RenderType.BAR);
        buffer.begin(SimpleBufferBuilder.Format.POS_COLOR, SimpleBufferBuilder.Mode.QUADS);
        quads.add(buffer);
        buffer.draw();
    }

    private static void rect(SimpleBufferBuilder b, int x, int y, int w, int h, int rgb) {
        if (w <= 0 || h <= 0) return;
        int c = abgr(rgb);
        b.pos(x, y).colour(c).endVertex();
        b.pos(x + w, y).colour(c).endVertex();
        b.pos(x, y + h).colour(c).endVertex();
        b.pos(x + w, y + h).colour(c).endVertex();
    }

    private static void text(ElementShader shader, int x, int y, String s, int rgb) {
        if (s == null || s.isEmpty()) return;
        shader.updateTextureUniform(FONT_UNIT);
        shader.updateRenderTypeUniform(ElementShader.RenderType.FONT);
        buffer.begin(SimpleBufferBuilder.Format.POS_TEX_COLOR, SimpleBufferBuilder.Mode.QUADS);
        font.generateVerticesForTexts(x, y, buffer, new SimpleFont.DisplayText(s, abgr(rgb)));
        buffer.draw();
    }

    /** FML's vertex colour: alpha, blue, green, red from the high byte down. */
    private static int abgr(int rgb) {
        return 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
    }
}
