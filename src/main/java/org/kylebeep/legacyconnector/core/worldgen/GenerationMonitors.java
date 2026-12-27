package org.kylebeep.legacyconnector.core.worldgen;

import com.google.common.collect.MapMaker;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;

/**
 * The plain monitors under which legacy land is made: a mod's generation monitor, its structure generators, its chunk generator, a block that works out
 * its shape. A generation worker takes one while it makes a chunk. So a thread that has one must not wait for a chunk: the worker making that chunk may
 * stand at this very monitor, and both would wait for good (a structure search on the server thread that reads a block or a biome of a chunk still being
 * made). A monitor cannot be lent as the mod locks are ({@code LegacyModLocks}), and a worker let in halfway through a layout would find the mod's random
 * and pieces in use.
 *
 * <p>Such a read gets the answer the same layout gets on a worker, which never waits either: the chunk is not loaded, and the biome is the generator's.
 * Asked only where a chunk is missing.
 */
public final class GenerationMonitors {
    /** Compared by identity and dropped with their owner. */
    private static final ConcurrentMap<Object, Boolean> MONITORS = new MapMaker().weakKeys().makeMap();
    private static final Set<Object> ALL = MONITORS.keySet();

    private GenerationMonitors() {}

    /** From now on {@code monitor} is one that generation workers take. */
    public static <T> T add(T monitor) {
        MONITORS.putIfAbsent(monitor, Boolean.TRUE);
        return monitor;
    }

    /**
     * How many blocks' monitors a thread has: a legacy block works out its shape in its own fields, one thread at a time, and generation asks for shapes too.
     * Counted, since there are thousands of them.
     */
    private static final ThreadLocal<int[]> BLOCKS = ThreadLocal.withInitial(() -> new int[1]);

    /** This thread has a block's monitor from here to {@link #leave}, which gets the answer. */
    public static int[] enter() {
        int[] here = BLOCKS.get();
        here[0]++;
        return here;
    }

    public static void leave(int[] here) {
        here[0]--;
    }

    /** Whether this thread has one of them, and so must not wait for a chunk. */
    public static boolean heldHere() {
        if (BLOCKS.get()[0] > 0) return true;
        for (Object monitor : ALL) if (monitor != null && Thread.holdsLock(monitor)) return true;
        return false;
    }
}
