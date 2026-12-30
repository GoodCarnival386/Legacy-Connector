package org.kylebeep.legacyconnector.compat.nei;

import net.minecraft.client.Minecraft;

/**
 * The part of the window an old page gives OpenGL itself while the page is shown smaller ({@link PageFit}). GregTech's structure preview sets its
 * viewport from the page's place on the screen and the page's own size, which know nothing of the scale: here it gets the place it has on the page.
 */
public final class PageWindow {
    private static double left, bottom, scale = 1;

    private PageWindow() {}

    /** From here to {@link #end}: the page's origin is at ({@code x}, {@code y}) of the screen and it is shown at {@code size} of its own. Client thread. */
    public static void begin(double x, double y, double size) {
        var window = Minecraft.getInstance().getWindow();
        begin(x * window.getGuiScale(), window.getHeight() - y * window.getGuiScale(), size, true);
    }

    static void begin(double leftPixel, double topPixel, double size, boolean pixels) {
        left = leftPixel;
        bottom = topPixel;
        scale = size;
    }

    public static void end() {
        scale = 1;
    }

    public static boolean active() {
        return scale != 1;
    }

    /** Runs {@code restore}, which sets a box read back from OpenGL: it has the page's scale already. */
    public static void asIs(Runnable restore) {
        double kept = scale;
        scale = 1;
        try {
            restore.run();
        } finally {
            scale = kept;
        }
    }

    /** A viewport or scissor box {x, y, width, height} in pixels from the bottom left. The whole window stays the whole window. */
    public static int[] box(int x, int y, int width, int height, int windowWidth, int windowHeight) {
        if (scale == 1 || x <= 0 && y <= 0 && width >= windowWidth && height >= windowHeight) return new int[] {x, y, width, height};
        int x0 = (int) Math.round(left + (x - left) * scale), y0 = (int) Math.round(bottom + (y - bottom) * scale);
        return new int[] {x0, y0, (int) Math.round(width * scale), (int) Math.round(height * scale)};
    }
}
