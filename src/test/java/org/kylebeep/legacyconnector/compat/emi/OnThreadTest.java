package org.kylebeep.legacyconnector.compat.emi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** A reload that waits for the game's thread goes on after the game threw its queue away (a world was left while EMI loaded). */
class OnThreadTest {
    @Test
    void aDroppedTaskIsAskedForAgainAndRunsOnce() {
        try (var game = Executors.newSingleThreadExecutor()) {
            var asked = new AtomicInteger();
            var ran = new AtomicInteger();
            Assertions.assertTimeoutPreemptively(Duration.ofSeconds(20), () -> OnThread.run(task -> {
                if (asked.getAndIncrement() > 0) game.execute(task); // the first one is lost
            }, ran::incrementAndGet, 20));
            assertEquals(1, ran.get());
        }
    }

    @Test
    void aSlowTaskRunsOnceAndAFailureComesBack() {
        try (var game = Executors.newSingleThreadExecutor()) {
            var ran = new AtomicInteger();
            game.execute(() -> sleep(150)); // busy: the task is asked for several times
            OnThread.run(game, () -> {
                ran.incrementAndGet();
                sleep(100);
            }, 20);
            OnThread.run(game, () -> { }, 1000);
            assertEquals(1, ran.get());
            assertThrows(IllegalArgumentException.class, () -> OnThread.run(game, () -> {
                throw new IllegalArgumentException();
            }, 1000));
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
