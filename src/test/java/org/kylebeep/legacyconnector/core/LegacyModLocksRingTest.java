package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Generators of several mods that call into each other on workers at the same time. */
class LegacyModLocksRingTest {
    @BeforeEach
    void noServer() {
        LegacyModLocks.serverForTests = new Thread(() -> {});
    }

    @AfterEach
    void reset() {
        LegacyModLocks.serverForTests = null;
    }

    private static void ring(int size) throws Exception {
        // one lock per module or class loader: classes of modules of the JDK stand for the mods
        Class<?>[] mods = {String.class, java.sql.Connection.class, java.util.logging.Logger.class};
        CyclicBarrier allHold = new CyclicBarrier(size);
        AtomicInteger through = new AtomicInteger();
        Thread[] workers = new Thread[size];
        for (int i = 0; i < size; i++) {
            ReentrantLock own = LegacyModLocks.of(mods[i]), next = LegacyModLocks.of(mods[(i + 1) % size]);
            workers[i] = new Thread(() -> LegacyModLocks.generation(own, () -> {
                try {
                    allHold.await();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                LegacyModLocks.generation(next, through::incrementAndGet);
            }), "ring " + i);
            workers[i].setDaemon(true);
        }
        for (Thread w : workers) w.start();
        for (Thread w : workers) w.join(10_000);
        for (Thread w : workers) assertFalse(w.isAlive(), w + " waits for ever");
        assertEquals(size, through.get());
        for (int i = 0; i < size; i++) assertFalse(LegacyModLocks.of(mods[i]).isLocked());
    }

    @Test
    void twoModsThatWantEachOthersTurnGoOn() throws Exception {
        ring(2);
    }

    @Test
    void threeInARingGoOn() throws Exception {
        ring(3);
    }

    @Test
    void whoOnlyWaitsKeepsItsPlace() throws Exception {
        ReentrantLock lock = LegacyModLocks.of(String.class);
        AtomicInteger inside = new AtomicInteger(), most = new AtomicInteger();
        Thread[] workers = new Thread[4];
        for (int i = 0; i < workers.length; i++) {
            workers[i] = new Thread(() -> LegacyModLocks.generation(lock, () -> {
                most.accumulateAndGet(inside.incrementAndGet(), Math::max);
                try {
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    // the test is over
                }
                inside.decrementAndGet();
            }));
            workers[i].start();
        }
        for (Thread w : workers) w.join(10_000);
        assertEquals(1, most.get());
    }
}
