package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

/** A part of a resource reload that a worker thread hands to the game's thread (#114: HBM's Nuclear Tech Mod uploads its models in ModelBakeEvent). */
class GameThreadCallsTest {
    @Test
    void workRunsOnTheGamesThreadAndIsAwaited() throws Exception {
        Thread[] game = new Thread[1], ran = new Thread[1];
        try (ExecutorService loop = Executors.newSingleThreadExecutor()) {
            loop.submit(() -> game[0] = Thread.currentThread()).get();
            GameThreadCalls.run("a test", () -> false, loop, 10_000, () -> ran[0] = Thread.currentThread());
            assertSame(game[0], ran[0]);
        }
    }

    @Test
    void whatItThrowsIsThrownToTheReload() {
        try (ExecutorService loop = Executors.newSingleThreadExecutor()) {
            assertThrows(NoSuchMethodError.class, () -> GameThreadCalls.run("a test", () -> false, loop, 10_000, () -> { throw new NoSuchMethodError("x"); }));
        }
    }

    @Test
    void gameThreadWaitingForTheReloadDoesNotHangIt() {
        Runnable[] kept = new Runnable[1];
        int[] runs = new int[1];
        GameThreadCalls.run("a test", () -> false, r -> kept[0] = r, 50, () -> runs[0]++);
        assertEquals(1, runs[0]);
        kept[0].run(); // the game's thread gets to it after all
        assertEquals(1, runs[0]);
    }
}
