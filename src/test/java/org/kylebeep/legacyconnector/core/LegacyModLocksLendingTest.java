package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * A mod's tick handler that asks for a chunk nobody made yet waits for workers that need the same mod's turn for its generation handlers. The old game
 * made the chunk in the middle of the call; here every handler waited five seconds for the lock, and a new world stood still.
 */
class LegacyModLocksLendingTest {
    private static final int WORKERS = 4, EVENTS = 25;

    private final AtomicInteger running = new AtomicInteger(), most = new AtomicInteger(), runs = new AtomicInteger();

    private void handler() {
        most.accumulateAndGet(running.incrementAndGet(), Math::max);
        runs.incrementAndGet();
        Thread.yield();
        running.decrementAndGet();
    }

    private List<Thread> workers(Runnable event) {
        var workers = new ArrayList<Thread>();
        for (int i = 0; i < WORKERS; i++) {
            var worker = new Thread(() -> {
                for (int n = 0; n < EVENTS; n++) event.run();
            });
            worker.setDaemon(true);
            worker.start();
            workers.add(worker);
        }
        return workers;
    }

    private static boolean finished(List<Thread> workers, long seconds) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        try {
            for (var worker : workers) worker.join(Math.max(1, TimeUnit.NANOSECONDS.toMillis(end - System.nanoTime())));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return workers.stream().noneMatch(Thread::isAlive);
    }

    private void checkTickThatWaitsFor(Runnable event) {
        var done = new boolean[1];
        LegacyTickTurns.run(getClass(), () -> LegacyModLocks.lending(() -> done[0] = finished(workers(event), 4)));
        assertTrue(done[0], "the workers did not get the mod's turn while its tick waited for them");
        assertEquals(WORKERS * EVENTS, runs.get());
        assertEquals(1, most.get(), "one at a time, as on the old game's one thread");
    }

    @Test
    void generationHandlersRunWhileTheTickWaitsForTheChunk() {
        checkTickThatWaitsFor(() -> {
            var turn = LegacyModLocks.forHandler(LegacyModLocks.of(getClass()));
            try {
                handler();
            } finally {
                if (turn != null) turn.unlock();
            }
        });
    }

    @Test
    void generatorsRunWhileTheTickWaitsForTheChunk() {
        checkTickThatWaitsFor(() -> LegacyModLocks.generation(LegacyModLocks.of(getClass()), this::handler));
    }

    @Test
    void aTickThatDoesNotWaitForAChunkKeepsItsTurn() {
        var early = new boolean[1];
        var workers = new ArrayList<Thread>();
        LegacyTickTurns.run(getClass(), () -> {
            workers.addAll(workers(() -> {
                var turn = LegacyModLocks.forHandler(LegacyModLocks.of(getClass()));
                try {
                    handler();
                } finally {
                    if (turn != null) turn.unlock();
                }
            }));
            finished(workers, 1);
            early[0] = runs.get() > 0;
        });
        assertFalse(early[0], "a handler ran in the middle of the mod's tick");
        assertTrue(finished(workers, 10));
        assertEquals(WORKERS * EVENTS, runs.get());
    }
}
