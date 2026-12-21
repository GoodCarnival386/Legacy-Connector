package org.kylepitcock.legacyconnector.v1_12_2.client;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * 1.12's {@code GameSettings.guiScale} as the plain field it was. Mods write it around their own computation and restore it (Botania's
 * {@code GuiLexicon.getMaxAllowedScale}: set 0, build a {@code ScaledResolution} for the largest scale, put the old value back), and the game
 * applied it only at the next window resize. The modern option resizes the window and rebuilds the open screen on every change, which re-entered
 * the legacy screen's {@code initGui} that made the write (StackOverflowError, #470).
 *
 * <p>A legacy write is kept here and read back by legacy code at once ({@link #read}); the modern option is changed once, later (the next task
 * of the render thread, after the screen's init returned), and only when the written value still differs from it. Render thread only.
 */
public final class LegacyGuiScale {
    private static Integer pending;
    private static boolean scheduled;

    private LegacyGuiScale() {}

    /** The value legacy code sees: its own last write until that is applied, else the game's option. */
    public static int read(IntSupplier modern) {
        Integer p = pending;
        return p != null ? p : modern.getAsInt();
    }

    /** A legacy write: visible to legacy reads now, applied to the game's option by {@code defer} (only if it still differs then). */
    public static void write(int value, Consumer<Runnable> defer, IntSupplier modern, IntConsumer apply) {
        pending = Math.max(0, value);
        if (scheduled) return;
        scheduled = true;
        defer.accept(() -> flush(modern, apply));
    }

    static void flush(IntSupplier modern, IntConsumer apply) {
        scheduled = false;
        Integer p = pending;
        pending = null;
        if (p != null && p != modern.getAsInt()) apply.accept(p);
    }

    /** Tests only. */
    static void reset() {
        pending = null;
        scheduled = false;
    }
}
