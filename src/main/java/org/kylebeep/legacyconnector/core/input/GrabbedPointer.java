package org.kylebeep.legacyconnector.core.input;

/**
 * Where LWJGL 2 said the mouse is while the game holds it. {@code Mouse.poll()} (2.9.3), once a frame: held, the position moves by what the mouse moved
 * and is then cut to the window, starting from where the pointer was when it was taken; so after a long turn to the right {@code getX()} is the window's
 * last column, and the first turn back leaves it. Free, the position is the pointer's. Today's game counts a held mouse without bounds instead
 * (positions such as -4549).
 *
 * <p>One axis pair, positions in window pixels from the top left as the game has them. Used on the render thread.
 */
public final class GrabbedPointer {
    /** The game's own. */
    public static final GrabbedPointer GAME = new GrabbedPointer();

    /** {@code Mouse.setClipMouseCoordinatesToWindow}. */
    public volatile boolean clip = !Boolean.getBoolean("org.lwjgl.input.Mouse.allowNegativeMouseCoords");

    private boolean held;
    private boolean seen;
    private double lastX;
    private double lastY;
    private double x;
    private double y;

    /** What the game counts now, and the window's size: every frame, and before each answer. */
    public void poll(double rawX, double rawY, boolean grabbed, int width, int height) {
        if (!grabbed || !seen) {
            x = rawX;
            y = rawY;
        } else if (held) {
            x += rawX - lastX;
            y += rawY - lastY;
        } // else it was taken just now: the game put its own count to the middle, which moved nothing
        if (grabbed && clip) {
            x = cut(x, width);
            y = cut(y, height);
        }
        held = grabbed;
        seen = true;
        lastX = rawX;
        lastY = rawY;
    }

    private static double cut(double at, int size) {
        return Math.min(size - 1, Math.max(0, at));
    }

    /** {@code Mouse.setCursorPosition} while the mouse is held: only the position told changes. */
    public void put(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }
}
