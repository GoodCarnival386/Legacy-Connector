package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

class RendererReloadTest {
    private final List<Runnable> tasks = new ArrayList<>();
    private int reloads;

    @Test
    void outsideADrawItRunsAtOnce() {
        RendererReload.request(true, tasks::add, () -> reloads++);
        assertEquals(1, reloads);
        assertEquals(0, tasks.size());
    }

    @Test
    void insideADrawItWaitsAndRunsOnce() {
        for (int i = 0; i < 3; i++) RendererReload.request(false, tasks::add, () -> reloads++);
        assertEquals(0, reloads);
        runTasks();
        assertEquals(1, reloads);
        RendererReload.request(false, tasks::add, () -> reloads++);
        runTasks();
        assertEquals(2, reloads, "a later request is a reload of its own");
    }

    @Test
    void aDroppedRequestDoesNotStopTheNext() {
        RendererReload.request(false, tasks::add, () -> reloads++);
        tasks.clear(); // Minecraft.disconnect drops the waiting tasks
        RendererReload.request(false, tasks::add, () -> reloads++);
        runTasks();
        assertEquals(1, reloads);
    }

    /**
     * Sodium's reload waits, without a limit, for its chunk builder threads to end, and one of them stands before the turn of the legacy renderers, which the
     * renderer that asks for the reload has. Leaving the world does the same.
     */
    @Test
    void aReloadWithinADrawDoesNotWaitForAMesherThatWaitsForTheDraw() throws Exception {
        var drawing = new java.util.concurrent.CountDownLatch(1);
        var mesher = new Thread(() -> {
            try {
                drawing.await();
            } catch (InterruptedException e) {
                return;
            }
            RenderContext.releaseItemLock(RenderContext.holdItemLock());
        }, "test mesher");
        var frame = new Thread(() -> {
            boolean held = RenderContext.holdItemLock();
            try {
                drawing.countDown();
                while (mesher.getState() == Thread.State.NEW || mesher.getState() == Thread.State.RUNNABLE) Thread.onSpinWait(); // until it waits for the turn
                RendererReload.request(RendererReload.mayEndMeshers(true), tasks::add, () -> {
                    join(mesher);
                    reloads++;
                });
            } finally {
                RenderContext.releaseItemLock(held);
            }
            runTasks();
        }, "test frame");
        for (var thread : List.of(mesher, frame)) {
            thread.setDaemon(true); // a dead lock fails the test, not the run
            thread.start();
        }
        frame.join(10_000);
        org.junit.jupiter.api.Assertions.assertFalse(frame.isAlive(), "the frame waits for a mesher that waits for the frame");
        assertEquals(1, reloads);
        org.junit.jupiter.api.Assertions.assertTrue(RendererReload.mayEndMeshers(true), "outside a draw nothing is put off");
        org.junit.jupiter.api.Assertions.assertFalse(RendererReload.mayEndMeshers(false), "another thread never does it itself");
    }

    private static void join(Thread thread) {
        try {
            thread.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private void runTasks() {
        List<Runnable> now = new ArrayList<>(tasks);
        tasks.clear();
        now.forEach(Runnable::run);
    }
}
