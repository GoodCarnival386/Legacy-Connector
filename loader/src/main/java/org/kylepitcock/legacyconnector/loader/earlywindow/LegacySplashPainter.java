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
 * Mojang logo in red, the memory bar (1.12.2), then one bar per loading phase with "title - message" above it and step/steps in it.
 * Its colours are the ones of Forge's {@code splash.properties} defaults. Sizes follow the old screen (bars 400 wide, 20 high, 55
 * apart) in the window's scale and shrink to fit a small window.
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

        // the page
        bars(shader, b -> rect(b, 0, 0, w, h, BACKGROUND));

        // Mojang logo: the two halves of the game's mojangstudios texture side by side, as FML draws it, in the old red
        int logoW = Math.min(512 * s, w * 4 / 5), logoH = logoW / 4;
        int logoX = (w - logoW) / 2, logoY = Math.max(36 * s, h / 2 - logoH - 130 * s);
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

        int barW = Math.min(400 * s, w - 40 * s), barH = 20 * s, x = (w - barW) / 2;

        // memory (1.12.2): used of max, green, yellow past 75 %, red past 85 %
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory(), used = rt.totalMemory() - rt.freeMemory();
        float share = max <= 0 ? 0 : Math.min(1F, used / (float) max);
        int memColour = share < 0.75F ? MEMORY_GOOD : share < 0.85F ? MEMORY_WARN : MEMORY_LOW;
        int memY = 10 * s;
        String mem = "Memory Used / Total: " + (used >> 20) + " MB / " + (max >> 20) + " MB";
        drawBar(shader, x, memY, barW, barH, share, mem, null, memColour, frame);

        // the loading phases
        int y = logoY + logoH + 30 * s;
        List<ProgressMeter> meters = StartupNotificationManager.getCurrentProgress();
        int gap = 55 * s;
        for (ProgressMeter m : meters) {
            if (y + gap > h - 10 * s) break;
            String label = m.label() == null ? "" : m.label().getText();
            String head = label == null || label.isEmpty() || label.equals(m.name()) ? m.name() : m.name() + " - " + label;
            int steps = m.steps();
            float progress = steps <= 0 ? -1 : Math.min(1F, m.current() / (float) steps);
            String count = steps <= 0 ? null : m.current() + "/" + steps;
            drawBar(shader, x, y, barW, barH, progress, head, count, BAR, frame);
            y += gap;
        }

        if (!title.isEmpty()) text(shader, 6 * s, h - 22 * s, title, 0x808080);
    }

    /** Title above, then the bordered bar; progress below 0 is an indeterminate bar (a sliding block). */
    private static void drawBar(ElementShader shader, int x, int y, int w, int h, float progress, String head, String inBar, int colour, int frame) {
        int textH = 20 * fontScale;
        text(shader, x, y, head, FONT);
        int by = y + textH;
        bars(shader, b -> {
            rect(b, x, by, w, h, BAR_BORDER);
            rect(b, x + fontScale, by + fontScale, w - 2 * fontScale, h - 2 * fontScale, BAR_BACKGROUND);
            int inner = w - 2 * fontScale;
            if (progress >= 0) {
                rect(b, x + fontScale, by + fontScale, Math.round(inner * progress), h - 2 * fontScale, colour);
            } else {
                int block = inner / 5, travel = inner - block;
                int pos = (int) Math.abs(((frame * 3L) % (2L * Math.max(1, travel))) - travel);
                rect(b, x + fontScale + pos, by + fontScale, block, h - 2 * fontScale, colour);
            }
        });
        if (inBar != null) text(shader, x + (w - font.stringWidth(inBar)) / 2, by + 2 * fontScale, inBar, FONT);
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
