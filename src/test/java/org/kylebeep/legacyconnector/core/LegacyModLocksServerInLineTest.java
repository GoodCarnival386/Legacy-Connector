package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** The server thread stands in line for one mod's turn with another in its hands: whoever wants that one waits, unless nobody would ever go on. */
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LegacyModLocksServerInLineTest {
    /** One lock per module: classes of modules of the JDK stand for the mods. */
    private static final Class<?> MOD = String.class, OTHER = java.sql.Connection.class;
    private final AtomicBoolean generated = new AtomicBoolean();
    private final CountDownLatch generating = new CountDownLatch(1), serverDone = new CountDownLatch(1);
    /** Threads inside the code of the mod the server ticks. */
    private final AtomicInteger inside = new AtomicInteger(), most = new AtomicInteger();

    @AfterEach
    void reset() {
        generated.set(true);
        LegacyModLocks.serverForTests = null;
    }

    private static Thread start(Runnable body) {
        Thread t = new Thread(body);
        t.setDaemon(true);
        t.start();
        return t;
    }

    private void insideTheMod() {
        most.accumulateAndGet(inside.incrementAndGet(), Math::max);
        long end = System.nanoTime() + 300_000_000L; // running, as a mod's code does: a sleeping server thread counts as one that waits for a chunk
        while (System.nanoTime() < end) Thread.onSpinWait();
        inside.decrementAndGet();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** A worker in a long generator of {@code mod}: it runs until {@link #generated}. */
    private Thread generator(Class<?> mod) throws InterruptedException {
        Thread worker = start(() -> LegacyModLocks.generation(LegacyModLocks.of(mod), () -> {
            generating.countDown();
            while (!generated.get()) Thread.onSpinWait();
        }));
        assertTrue(generating.await(5, TimeUnit.SECONDS));
        return worker;
    }

    private Thread server(Runnable body) {
        Thread server = new Thread(() -> {
            body.run();
            serverDone.countDown();
        });
        server.setDaemon(true);
        LegacyModLocks.serverForTests = server;
        server.start();
        return server;
    }

    private static void untilItStands(Thread server) {
        while (server.getState() != Thread.State.TIMED_WAITING) Thread.onSpinWait();
    }

    @Test
    void aDimensionIsNotPopulatedBesideTheModsTick() throws Exception {
        generator(MOD);
        Thread server = server(() -> {
            LegacyModLocks.TickLock ticks = LegacyModLocks.ticks(MOD);
            if (!ticks.lockPatiently()) return;
            insideTheMod();
            ticks.unlock();
        });
        untilItStands(server);
        AtomicInteger populated = new AtomicInteger();
        Thread worker = start(() -> LegacyModLocks.population("a provider of the mod", null, 0, 0, () -> {
            insideTheMod();
            populated.incrementAndGet();
        }));
        sleep(800); // four looks of 50 ms took the server for one that waits for a chunk
        assertEquals(0, populated.get(), "populated while the server thread had the mod's turn");
        generated.set(true);
        worker.join(5000);
        assertTrue(serverDone.await(5, TimeUnit.SECONDS));
        assertEquals(1, populated.get());
        assertEquals(1, most.get(), "two threads were in the mod at once");
    }

    @Test
    void aGeneratorWaitsForTheHandlerThatStandsInLineForAnotherMod() throws Exception {
        generator(OTHER);
        Thread server = server(() -> LegacyModLocks.serverSide(LegacyModLocks.of(MOD), () -> {
            LegacyModLocks.Turn other = LegacyModLocks.forHandler(LegacyModLocks.of(OTHER));
            insideTheMod();
            if (other != null) other.unlock();
        }));
        untilItStands(server);
        Thread worker = start(() -> LegacyModLocks.generation(LegacyModLocks.of(MOD), this::insideTheMod));
        sleep(800);
        assertEquals(0, most.get(), "the generator ran beside the handler");
        generated.set(true);
        worker.join(5000);
        assertTrue(serverDone.await(5, TimeUnit.SECONDS));
        assertEquals(1, most.get(), "two threads were in the mod at once");
    }

    private void standsHolding(java.util.function.Consumer<java.util.concurrent.locks.ReentrantLock> wait) throws Exception {
        generator(OTHER);
        var wanted = LegacyModLocks.of(OTHER);
        Thread server = server(() -> LegacyModLocks.serverSide(LegacyModLocks.of(MOD), () -> {
            wait.accept(wanted);
            insideTheMod();
        }));
        while (!wanted.hasQueuedThread(server)) Thread.onSpinWait();
        Thread worker = start(() -> LegacyModLocks.generation(LegacyModLocks.of(MOD), this::insideTheMod));
        sleep(800);
        assertEquals(0, most.get(), "ran beside the server thread, which has the mod's turn");
        generated.set(true);
        worker.join(5000);
        assertTrue(serverDone.await(5, TimeUnit.SECONDS));
        assertEquals(1, most.get(), "two threads were in the mod at once");
    }

    @Test
    void theServerStandsInLineForAGeneratorCall() throws Exception {
        standsHolding(lock -> LegacyModLocks.generation(lock, () -> {}));
    }

    @Test
    void theServerStandsInLineForACommand() throws Exception {
        standsHolding(lock -> LegacyModLocks.serverSide(lock, () -> {}));
    }

    /** The server thread reads saved data and calls into a mod there, whose generator asks for the same data. */
    @Test
    void aGeneratorAsksForTheDataWhoseReaderWantsItsTurn() throws Exception {
        var turns = new SavedDataTurns();
        var lock = LegacyModLocks.of(OTHER);
        var reading = new CountDownLatch(1);
        Thread worker = start(() -> LegacyModLocks.generation(lock, () -> {
            generating.countDown();
            try {
                reading.await();
            } catch (InterruptedException e) {
                return;
            }
            turns.one("x", () -> 1);
        }));
        assertTrue(generating.await(5, TimeUnit.SECONDS));
        server(() -> turns.one("x", () -> {
            reading.countDown();
            LegacyModLocks.generation(lock, () -> {});
            return 1;
        }));
        assertTrue(serverDone.await(5, TimeUnit.SECONDS), "each waits for the other");
        worker.join(5000);
        assertFalse(worker.isAlive());
    }

    /** A level is emptied while the server thread has a mod's turn: the workers it waits for get that turn, one after the other. */
    @Test
    void aWorkerTheUnloadWaitsForHasTheModsTurn() throws Exception {
        var lock = LegacyModLocks.of(MOD);
        var work = new AtomicBoolean(true);
        var turn = new AtomicBoolean();
        var through = new AtomicBoolean();
        server(() -> LegacyModLocks.serverSide(lock, () -> {
            start(() -> LegacyModLocks.generation(lock, () -> {
                turn.set(LegacyModLocks.holdsAny());
                work.set(false);
            }));
            through.set(LevelUnloads.settle(work::get, () -> java.util.concurrent.locks.LockSupport.parkNanos(1_000_000), TimeUnit.SECONDS.toNanos(10)));
        }));
        assertTrue(serverDone.await(15, TimeUnit.SECONDS));
        assertTrue(through.get(), "the work was not done in time");
        assertTrue(turn.get(), "ran without the mod's turn");
    }

    /** The server thread holds the first mod and wants the second, whose generator calls into the first: that one goes on, long before the server gives up. */
    @Test
    void aGeneratorTheServerWaitsForGoesOn() throws Exception {
        CountDownLatch calls = new CountDownLatch(1);
        AtomicInteger through = new AtomicInteger();
        Thread worker = start(() -> LegacyModLocks.generation(LegacyModLocks.of(OTHER), () -> {
            generating.countDown();
            try {
                calls.await();
            } catch (InterruptedException e) {
                return;
            }
            LegacyModLocks.generation(LegacyModLocks.of(MOD), through::incrementAndGet);
        }));
        assertTrue(generating.await(5, TimeUnit.SECONDS));
        AtomicBoolean had = new AtomicBoolean();
        Thread server = server(() -> LegacyModLocks.serverSide(LegacyModLocks.of(MOD), () -> {
            LegacyModLocks.Turn other = LegacyModLocks.forHandler(LegacyModLocks.of(OTHER));
            had.set(other != null);
            if (other != null) other.unlock();
        }));
        untilItStands(server);
        calls.countDown();
        worker.join(4000);
        assertFalse(worker.isAlive(), "the ring held until the server gave up");
        assertEquals(1, through.get());
        assertTrue(serverDone.await(5, TimeUnit.SECONDS));
        assertTrue(had.get(), "the server got its turn");
    }

    /** The holder waits for something else, perhaps the chunk the worker makes: it goes on without a lock, as before. */
    @Test
    void aWorkerGoesOnWhenTheServersTurnMayNeverCome() throws Exception {
        CountDownLatch chunk = new CountDownLatch(1);
        start(() -> LegacyModLocks.generation(LegacyModLocks.of(MOD), () -> {
            generating.countDown();
            try {
                chunk.await();
            } catch (InterruptedException e) {
                // the test is over
            }
        }));
        assertTrue(generating.await(5, TimeUnit.SECONDS));
        Thread server = server(() -> {
            LegacyModLocks.TickLock ticks = LegacyModLocks.ticks(MOD);
            if (ticks.lockPatiently()) ticks.unlock();
        });
        untilItStands(server);
        Thread worker = start(() -> LegacyModLocks.population("a provider of the mod", null, 0, 0, chunk::countDown));
        worker.join(4000);
        assertFalse(worker.isAlive(), "both waited until the server gave up");
        assertTrue(serverDone.await(5, TimeUnit.SECONDS));
    }
}
