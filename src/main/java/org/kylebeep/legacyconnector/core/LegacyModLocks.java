package org.kylebeep.legacyconnector.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * One lock per legacy mod. 1.7.10 ran world generation, packet handlers and commands on the server thread, so mods keep
 * the state they share between them in plain fields (CustomOreGen's per-world caches and wireframe buffers). Modern
 * generation runs on worker threads: a mod's generators, its server-side packet handlers and its commands hold its lock
 * so they do not run at the same time.
 *
 * <p>The server thread may hold a mod's lock while it waits for a chunk that a worker generates with that mod's generator
 * (a command reading a far block, a spawner in a tick handler asking for the height of a new chunk). The old game generated that chunk in the middle
 * of the call. So a thread that waits for a chunk lends the locks it holds ({@link #lending}): the workers run that mod's code meanwhile, one at a
 * time. A worker that finds the lock held by a server thread that waits for anything else runs unlocked instead of waiting for ever.
 */
public final class LegacyModLocks {
    private static final Map<Object, OwnedLock> LOCKS = new ConcurrentHashMap<>();

    private LegacyModLocks() {}

    private static final class OwnedLock extends ReentrantLock {
        /** A generator found the server thread waiting with the lock in hand: until that thread lets go, the others need not find it out again. */
        volatile boolean keptByServer;
        /** The workers' turns while the holder waits for a chunk: without it they would all run the mod's code at once. */
        final ReentrantLock lent = new ReentrantLock(true);

        /** Fair: one generator after the other would keep the server thread waiting for a tick or chunk event. */
        OwnedLock() {
            super(true);
        }

        Thread holder() {
            return getOwner();
        }

        @Override
        public void unlock() {
            if (keptByServer && getHoldCount() == 1) keptByServer = false;
            super.unlock();
        }
    }

    /** The lock of the mod that {@code type} belongs to: its module (each legacy mod jar is a module of its own). */
    public static ReentrantLock of(Class<?> type) {
        return LOCKS.computeIfAbsent(key(type), k -> new OwnedLock());
    }

    private static Object key(Class<?> type) {
        Module module = type.getModule();
        return module.isNamed() ? module : type.getClassLoader() != null ? type.getClassLoader() : LegacyModLocks.class;
    }

    private static final Map<Object, TickLock> TICKS = new ConcurrentHashMap<>();

    /**
     * What a mod's server and world tick handlers hold: its world generators' lock and one that the {@code populate} of its own dimensions holds. That one is
     * apart because chunk events take the first on the server thread, which would stand still for a whole populated chunk each time.
     */
    public static final class TickLock {
        private final ReentrantLock population = new OwnedLock();
        private final ReentrantLock generators;

        private TickLock(ReentrantLock generators) {
            this.generators = generators;
        }

        public boolean tryLock() {
            if (!population.tryLock()) return false;
            if (generators.tryLock()) return true;
            population.unlock();
            return false;
        }

        /** Stands in line for both, a few seconds at most (a generator that waits for the server thread must not stop the game). */
        public boolean lockPatiently() {
            try {
                if (!population.tryLock(5, TimeUnit.SECONDS)) return false;
                if (generators.tryLock(5, TimeUnit.SECONDS)) return true;
                population.unlock();
            } catch (InterruptedException e) {
                if (population.isHeldByCurrentThread()) population.unlock();
                Thread.currentThread().interrupt();
            }
            return false;
        }

        public void unlock() {
            generators.unlock();
            population.unlock();
        }
    }

    /** The tick lock of the mod that {@code type} belongs to. */
    public static TickLock ticks(Class<?> type) {
        TickLock known = TICKS.get(key(type));
        return known != null ? known : TICKS.computeIfAbsent(key(type), k -> new TickLock(of(type)));
    }

    /** The lock of the mod whose code {@code object} is. */
    public static ReentrantLock of(Object object) {
        return of(object.getClass());
    }

    /** Runs server-thread code of a mod under its lock. */
    public static void serverSide(ReentrantLock lock, Runnable body) {
        if (lock == null) {
            body.run();
            return;
        }
        lock.lock();
        try {
            body.run();
        } finally {
            lock.unlock();
        }
    }

    /**
     * {@link #generation(ReentrantLock, Runnable)} for chunk {@code cx, cz} of {@code level}: workers waiting for the lock take their turn
     * nearest a player first ({@link org.kylebeep.legacyconnector.core.worldgen.GenerationTurns}), so an arriving player's chunks are
     * decorated before the rest of the view distance.
     */
    public static void generation(ReentrantLock lock, net.minecraft.server.level.ServerLevel level, int cx, int cz, Runnable body) {
        if (lock == null) {
            generation(lock, body);
            return;
        }
        try (var turn = org.kylebeep.legacyconnector.core.worldgen.GenerationTurns.turn(lock, level, cx, cz)) {
            generation(lock, body);
        }
    }

    /** Runs a mod's world generator (on a generation worker) under its lock, unless the server thread keeps it. */
    public static void generation(ReentrantLock lock, Runnable body) {
        generating(lock, () -> {
            // what the generator places past its region is queued when it has returned, with what it filled in by then
            org.kylebeep.legacyconnector.v1_7_10.bridge.DeferredGenWrites.beginRun();
            try {
                body.run();
            } finally {
                org.kylebeep.legacyconnector.v1_7_10.bridge.DeferredGenWrites.endRun();
            }
        });
    }

    /**
     * The {@code populate} of a mod dimension's own chunk provider, apart from the tick handlers of the mod that wrote it ({@link TickLock}): they do not
     * run in the middle of a building it registers somewhere before the first block stands. Take it before any lock of the generator.
     */
    public static void population(Object provider, net.minecraft.server.level.ServerLevel level, int cx, int cz, Runnable body) {
        if (provider.getClass().getName().startsWith("legacyconnector.")) { // the old game's own class: no mod's state
            body.run();
            return;
        }
        ReentrantLock lock = ticks(provider.getClass()).population;
        try (var turn = org.kylebeep.legacyconnector.core.worldgen.GenerationTurns.turn(lock, level, cx, cz)) {
            generating(lock, body);
        }
    }

    /** The server thread while it waits for a chunk, else null. */
    private static volatile Thread lender;

    /** Runs {@code wait}, in which this thread waits for a chunk: what it holds is lent to the workers that make the chunk. */
    public static void lending(Runnable wait) {
        Thread previous = lender;
        lender = Thread.currentThread();
        try {
            wait.run();
        } finally {
            lender = previous;
        }
    }

    /**
     * Takes a mod's turn for one of its event handlers: five seconds at most (a handler that waits on a chunk must not stop the game), at once when the
     * holder waits for a chunk itself.
     *
     * @return what the caller unlocks afterwards, or null when the handler has to run without a lock
     */
    public static ReentrantLock forHandler(ReentrantLock lock) {
        return turn(lock, TimeUnit.SECONDS.toNanos(5));
    }

    private static void generating(ReentrantLock lock, Runnable body) {
        ReentrantLock locked = turn(lock, Long.MAX_VALUE);
        try {
            body.run();
        } finally {
            if (locked != null) locked.unlock();
        }
    }

    /** Stands in line for {@code lock}, {@code limit} nanoseconds at most: the lock to give back, or null when the caller runs without one. */
    private static ReentrantLock turn(ReentrantLock lock, long limit) {
        long start = System.nanoTime();
        try {
            int parked = 0;
            while (true) {
                if (((OwnedLock) lock).keptByServer && !lock.isHeldByCurrentThread()) break;
                Thread lending = lender;
                if (lending != null && lending != Thread.currentThread() && ((OwnedLock) lock).holder() == lending) {
                    ReentrantLock lent = ((OwnedLock) lock).lent;
                    return lent.tryLock(5, TimeUnit.SECONDS) ? lent : null;
                }
                if (lock.tryLock(50, TimeUnit.MILLISECONDS)) return lock;
                if (System.nanoTime() - start >= limit) break;
                // a server thread that holds the lock and keeps waiting (parked: for a chunk, perhaps this one) is not
                // going to release it; one that is running (building CustomOreGen's wireframes) will
                Thread holder = ((OwnedLock) lock).holder();
                boolean waiting = holder != null && isServerThread(holder) && holder.getState() != Thread.State.RUNNABLE;
                parked = waiting ? parked + 1 : 0;
                if (parked >= 4) {
                    ((OwnedLock) lock).keptByServer = true;
                    if (((OwnedLock) lock).holder() != holder) ((OwnedLock) lock).keptByServer = false; // let go just now
                    break;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    private static boolean isServerThread(Thread thread) {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null && server.getRunningThread() == thread;
    }
}
