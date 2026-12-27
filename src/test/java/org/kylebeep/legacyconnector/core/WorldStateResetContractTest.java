package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** What the reset at the end of a world promises its users. */
class WorldStateResetContractTest {
    @Test
    void everyActionRunsAndAThrowingOneDoesNotStopTheRest() {
        List<String> ran = new ArrayList<>();
        WorldStateReset.onServerStopped(() -> ran.add("first"));
        WorldStateReset.onServerStopped(() -> {
            throw new IllegalStateException("broken reset");
        });
        WorldStateReset.onServerStopped(() -> {
            throw new NoSuchFieldError("broken mod");
        });
        WorldStateReset.onServerStopped(() -> ran.add("last"));
        WorldStateReset.serverStopped();
        assertEquals(List.of("first", "last"), ran);
    }

    @Test
    void anActionRegisteredTwiceRunsOnce() {
        int[] runs = {0};
        Runnable action = () -> runs[0]++;
        WorldStateReset.onServerStopped(action);
        WorldStateReset.onServerStopped(action);
        WorldStateReset.serverStopped();
        assertEquals(1, runs[0]);
    }

    @Test
    void aWorldLocalIsEmptiedOnOtherThreadsToo() throws Exception {
        WorldLocal<String> local = new WorldLocal<>();
        WorldLocal<StringBuilder> made = new WorldLocal<>(StringBuilder::new);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            StringBuilder first = worker.submit(() -> {
                local.set("level");
                return made.get();
            }).get();
            WorldStateReset.serverStopped();
            assertNull(worker.submit(local::get).get());
            assertTrue(worker.submit(made::get).get() != first);
        } finally {
            worker.shutdown();
        }
    }

    @Test
    void aClientWorldLocalStartsFreshAfterLogout() {
        WorldLocal<StringBuilder> local = new WorldLocal<>(StringBuilder::new, true);
        local.get().append("old world");
        WorldStateReset.clientLoggedOut();
        assertEquals("", local.get().toString());
    }

    @Test
    void logoutReleasesTheValueOfAnIdleWorkerWithoutWakingIt() throws Exception {
        WorldLocal<Object> local = new WorldLocal<>(null, true);
        try (var worker = Executors.newSingleThreadExecutor()) {
            var ref = worker.submit(() -> {
                Object value = new Object();
                local.set(value);
                return new WeakReference<>(value);
            }).get(10, TimeUnit.SECONDS);
            System.gc();
            assertNotNull(ref.get(), "the worker held its last value before logout");
            WorldStateReset.clientLoggedOut();
            for (int i = 0; i < 50 && !ref.refersTo(null); i++) {
                System.gc();
                Thread.sleep(20);
            }
            assertTrue(ref.refersTo(null), "the worker must release the value even if it never calls get again");
        }
    }

    @Test
    void workStartedBeforeLogoutCannotWriteIntoTheNextGeneration() throws Exception {
        var local = new WorldLocal<String>(null, true);
        var started = new CountDownLatch(1);
        var resume = new CountDownLatch(1);
        try (var worker = Executors.newSingleThreadExecutor()) {
            var stale = worker.submit(() -> {
                long generation = local.generation();
                local.set("previous world");
                started.countDown();
                assertTrue(resume.await(10, TimeUnit.SECONDS));
                local.setIfCurrent(generation, "late result");
                return local.get();
            });
            try {
                assertTrue(started.await(10, TimeUnit.SECONDS));
                WorldStateReset.clientLoggedOut();
            } finally {
                resume.countDown();
            }
            assertNull(stale.get(10, TimeUnit.SECONDS));
            assertEquals("next world", worker.submit(() -> {
                local.setIfCurrent(local.generation(), "next world");
                return local.get();
            }).get(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void aSupplierAlreadyRunningAtStopCannotPublishItsPreviousGeneration() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        AtomicInteger attempts = new AtomicInteger();
        WorldLocal<Object> local = new WorldLocal<>(() -> {
            if (attempts.getAndIncrement() == 0) {
                entered.countDown();
                try {
                    if (!finish.await(10, TimeUnit.SECONDS)) throw new AssertionError("worker not released");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(e);
                }
            }
            return new Object();
        });
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            var old = worker.submit(local::get);
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            WorldStateReset.serverStopped();
            finish.countDown();
            Object previous = old.get(10, TimeUnit.SECONDS);
            Object first = worker.submit(local::get).get(10, TimeUnit.SECONDS);
            assertNotSame(previous, first);
            assertEquals(2, attempts.get());
            WorldStateReset.serverStopped();
            assertNotSame(first, worker.submit(local::get).get(10, TimeUnit.SECONDS));
            assertEquals(3, attempts.get());
        } finally {
            finish.countDown();
            worker.shutdownNow();
        }
    }
}
