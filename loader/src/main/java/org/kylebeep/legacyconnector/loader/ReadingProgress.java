package org.kylebeep.legacyconnector.loader;

import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.fml.loading.progress.StartupNotificationManager;

/**
 * A second bar in FML's early loading window while the classes of all legacy jars are read ("Reading legacy mods 12/63"): with coremods in a big set that takes
 * longer than the translations themselves, and it also happens before it is known whether anything is translated. Cosmetic like {@link TranslationProgress}.
 */
final class ReadingProgress implements AutoCloseable {
    private static final long BEAT = 40_000_000L;

    private final int total;
    private ProgressMeter bar;
    private int done;
    private long last = System.nanoTime();

    ReadingProgress(int total) {
        this.total = total;
        try {
            if (total > 0) bar = StartupNotificationManager.addProgressBar("Reading legacy mods", total);
        } catch (RuntimeException | LinkageError e) {
            bar = null;
        }
    }

    void starting(String fileName) {
        try {
            if (bar != null) bar.label("Reading legacy mods (" + Math.min(done + 1, total) + "/" + total + "): " + fileName);
        } catch (RuntimeException | LinkageError e) {
            bar = null;
        }
    }

    void finished() {
        done++;
        try {
            if (bar != null) bar.increment();
        } catch (RuntimeException | LinkageError e) {
            bar = null;
        }
    }

    /** Called for every class: lets the window repaint about 25 times a second. */
    void beat() {
        long now = System.nanoTime();
        if (now - last < BEAT) return;
        TranslationPool.heartbeat();
        last = System.nanoTime();
    }

    @Override
    public void close() {
        try {
            if (bar != null) {
                bar.complete();
                StartupNotificationManager.popBar(bar);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // cosmetic
        }
        bar = null;
    }
}
