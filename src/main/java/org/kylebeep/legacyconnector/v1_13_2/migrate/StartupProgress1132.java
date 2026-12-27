package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.util.StringUtil;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.fml.loading.progress.StartupNotificationManager;
import org.apache.commons.lang3.tuple.Pair;

/** Forge 25's {@code StartupProgressManager}: a mod's bars on the loading screen, here among FML's own. */
public final class StartupProgress1132 {
    private static final Map<Bar, Boolean> SHOWN = new ConcurrentHashMap<>();

    private StartupProgress1132() {}

    public static void start(String title, int steps, Consumer<Bar> work) {
        start(title, steps, false, work);
    }

    public static void start(String title, int steps, boolean timeEachStep, Consumer<Bar> work) {
        try (Bar bar = start(title, steps, timeEachStep)) {
            work.accept(bar);
        }
    }

    public static Bar start(String title, int steps) {
        return start(title, steps, false);
    }

    /** {@code timeEachStep} only put the time of each step into Forge's log. */
    public static Bar start(String title, int steps, boolean timeEachStep) {
        return new Bar(title, steps);
    }

    public static Iterator<Bar> barIterator() {
        return SHOWN.keySet().iterator();
    }

    /** Forge 25's {@code ProgressBar}. */
    public static final class Bar implements AutoCloseable {
        private final String title;
        private final int totalSteps;
        private final ProgressMeter meter;
        private int step;
        private String message = "";

        private Bar(String title, int totalSteps) {
            this.title = title;
            this.totalSteps = totalSteps;
            this.meter = StartupNotificationManager.addProgressBar(title, totalSteps);
            SHOWN.put(this, true);
        }

        public void step(Class<?> type, String... rest) {
            String name = type.getName();
            step(name.substring(name.lastIndexOf('.') + 1) + String.join(" ", rest)); // no space between the two in Forge 25 either
        }

        public synchronized void step(String message) {
            step++;
            this.message = StringUtil.stripColor(message);
            meter.increment();
            meter.label(title + " - " + this.message);
        }

        public synchronized Pair<Integer, String> getStepAndMessage() {
            return Pair.of(step, message);
        }

        public int getTotalSteps() {
            return totalSteps;
        }

        public String getTitle() {
            return title;
        }

        @Override
        public synchronized void close() {
            if (SHOWN.remove(this) != null) meter.complete();
        }
    }
}
