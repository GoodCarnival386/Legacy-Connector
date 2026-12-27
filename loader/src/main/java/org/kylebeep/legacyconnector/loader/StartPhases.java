package org.kylebeep.legacyconnector.loader;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Where a start spends its time while the legacy jars are found and translated: wall time and busy cores (the process's CPU time over the wall
 * time) of each phase, for one log line at the end. {@link #part} names a piece inside a phase; it is listed on its own and not added up.
 */
final class StartPhases {
    private final List<String> done = new ArrayList<>();
    private final long began = System.nanoTime(), beganCpu = cpu();
    private long last = began, lastCpu = beganCpu;

    /** Process CPU time in nanoseconds, or -1 where the JVM does not tell. */
    static long cpu() {
        return ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os ? os.getProcessCpuTime() : -1;
    }

    /** The phase that ran since the last mark ends here. */
    synchronized void end(String phase) {
        long now = System.nanoTime(), nowCpu = cpu();
        done.add(phase + " " + text(now - last, nowCpu - lastCpu, lastCpu >= 0 && nowCpu >= 0));
        last = now;
        lastCpu = nowCpu;
    }

    /** A piece of the running phase that took since {@code start} ({@link System#nanoTime}). */
    synchronized void part(String name, long start, long startCpu) {
        long nowCpu = cpu();
        done.add("(" + name + " " + text(System.nanoTime() - start, nowCpu - startCpu, startCpu >= 0 && nowCpu >= 0) + ")");
    }

    synchronized String summary() {
        long nowCpu = cpu();
        return String.join(", ", done) + "; all " + text(System.nanoTime() - began, nowCpu - beganCpu, beganCpu >= 0 && nowCpu >= 0);
    }

    static String text(long wall, long cpuTime, boolean known) {
        String ms = wall / 1_000_000 + " ms";
        return known && wall > 0 ? ms + " on " + String.format(Locale.ROOT, "%.1f", (double) cpuTime / wall) + " cores" : ms;
    }
}
