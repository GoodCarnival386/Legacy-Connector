package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.concurrent.FutureTask;
import org.junit.jupiter.api.Test;

class ReplacedInputTest {
    /** The original at the default sensitivity 0.5: (0.5 * 0.6 + 0.2)^3 * 8 = 1. */
    @Test
    void thePlayerTurnsByWhatTheHelperSays() {
        assertArrayEquals(new double[] {4, -3}, ReplacedInput.turn(4, 3, 0.5, false), 1e-6);
        assertArrayEquals(new double[] {4, 3}, ReplacedInput.turn(4, 3, 0.5, true), 1e-6);
    }

    @Test
    void aFailingHelperLeavesTheMouseToTheGame() {
        assertFalse(ReplacedInput.ask(this, () -> { throw new IllegalStateException("test"); }));
        assertFalse(ReplacedInput.asking());
        assertTrue(ReplacedInput.ask(this, ReplacedInput::asking));
    }

    @Test
    void aModsQueueIsEmptiedAndItsHookHeard() {
        int[] heard = new int[2];
        var queue = new ArrayDeque<FutureTask<?>>() {
            @Override
            public boolean isEmpty() {
                heard[0]++;
                return super.isEmpty();
            }
        };
        queue.add(new FutureTask<>(() -> heard[1]++, null));
        ReplacedInput.drain(queue);
        assertEquals(2, heard[0]);
        assertEquals(1, heard[1]);
        ReplacedInput.drain(null);
    }

    @Test
    void logoutCancelsTheQueueWithoutRunningOldTasksOrAskingTheFrameHook() {
        var queue = new ArrayDeque<FutureTask<?>>() {
            @Override
            public boolean isEmpty() {
                throw new AssertionError("logout must not invoke the frame hook");
            }
        };
        var first = new FutureTask<Void>(() -> { throw new AssertionError("old task ran"); });
        var second = new FutureTask<Void>(() -> { throw new AssertionError("old task ran"); });
        queue.add(first);
        queue.add(second);
        ReplacedInput.discard(queue);
        assertTrue(first.isCancelled());
        assertTrue(second.isCancelled());
        assertEquals(0, queue.size());
    }
}
