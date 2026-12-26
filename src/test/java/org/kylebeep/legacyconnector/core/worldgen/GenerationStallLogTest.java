package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.locks.ReentrantLock;
import org.junit.jupiter.api.Test;

class GenerationStallLogTest {
    private final GenerationStallLog.Watch watch = new GenerationStallLog.Watch(60);

    @Test
    void stepsUnderWayThatDoNotEndAreReportedOnce() {
        assertNull(watch.look(0, 10, 4, 0, false));
        assertNull(watch.look(55, 10, 4, 100, false));
        assertNotNull(watch.look(60, 10, 4, 200, false)); // the server ticks on: the chunks are missing all the same
        for (int t = 65; t < 1000; t += 5) assertNull(watch.look(t, 10, 4, t, false));
        assertNull(watch.look(1000, 10, 5, 1000, false)); // it got on
        assertNotNull(watch.look(1060, 10, 5, 1060, false));
    }

    @Test
    void slowLandThatGetsOnIsNone() {
        for (int t = 0; t < 1000; t += 50) assertNull(watch.look(t, 1000, t, 0, false));
    }

    @Test
    void aServerWithNothingToGenerateIsNone() {
        for (int t = 0; t < 1000; t += 5) assertNull(watch.look(t, 7, 7, t, false));
        for (int t = 1000; t < 2000; t += 5) assertNull(watch.look(t, 7, 7, 1000, true)); // paused
        assertNull(watch.look(2000, 7, 7, 1000, false));
        assertNotNull(watch.look(2060, 7, 7, 1000, false)); // the server thread itself hangs
    }

    @Test
    void aWorldGetsAFewReportsAtMost() {
        int n = 0;
        for (int t = 0; t < 10_000; t++) if (watch.look(t, 1_000_000, t / 100, 0, false) != null) n++;
        assertEquals(GenerationStallLog.MAX_REPORTS, n);
    }

    @Test
    void theDumpNamesTheLockAndItsHolder() throws Exception {
        ReentrantLock lock = new ReentrantLock();
        CountDownLatch end = new CountDownLatch(1), held = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            lock.lock();
            try {
                held.countDown();
                end.await();
            } catch (InterruptedException e) {
                // the test is over
            } finally {
                lock.unlock();
            }
        }, "stall test holder");
        Thread waiter = new Thread(() -> {
            lock.lock();
            lock.unlock();
        }, "stall test server");
        holder.start();
        held.await();
        waiter.start();
        while (waiter.getState() != Thread.State.WAITING) Thread.sleep(5);
        try {
            String dump = GenerationStallLog.dump(waiter);
            assertTrue(dump.contains("\"stall test server\" WAITING on java.util.concurrent.locks.ReentrantLock"), dump);
            assertTrue(dump.contains("held by \"stall test holder\""), dump);
        } finally {
            end.countDown();
            holder.join();
            waiter.join();
        }
    }

    @Test
    void anErrorEndsTheStep() {
        Error error = new NoClassDefFoundError("x");
        var step = GenerationStallLog.errorAsResult(() -> {
            throw error;
        });
        assertTrue(step.isCompletedExceptionally());
        assertSame(error, step.handle((done, e) -> e).join());
        assertThrows(IllegalStateException.class, () -> GenerationStallLog.errorAsResult(() -> {
            throw new IllegalStateException();
        }));
    }

    @Test
    void onlyThreadsAtWorkAreShown() {
        assertFalse(GenerationStallLog.generates(new StackTraceElement[] {new StackTraceElement("java.util.concurrent.ForkJoinPool", "awaitWork", null, 1)}));
        assertTrue(GenerationStallLog.generates(new StackTraceElement[] {new StackTraceElement("some.mod.Caves", "dig", null, 1),
                new StackTraceElement("net.minecraft.world.level.levelgen.feature.Feature", "place", null, 1)}));
    }
}
