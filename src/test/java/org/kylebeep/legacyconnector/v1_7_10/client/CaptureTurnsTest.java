package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(30)
class CaptureTurnsTest {
    private static final ThreadLocal<Boolean> RENDER = ThreadLocal.withInitial(() -> false);
    private final CaptureTurns turns = new CaptureTurns(RENDER::get);
    private final List<String> order = Collections.synchronizedList(new ArrayList<>());

    private Thread start(String name, boolean render) {
        Thread t = new Thread(() -> {
            RENDER.set(render);
            turns.lock();
            try {
                order.add(name);
            } finally {
                turns.unlock();
            }
        }, name);
        t.setDaemon(true);
        t.start();
        return t;
    }

    private void until(int turn, int meshers) throws InterruptedException {
        while (turns.waiting()[0] != turn || turns.waiting()[1] != meshers) Thread.sleep(1);
    }

    @Test
    void aFrameWaitsForOneMesherNotForAll() throws InterruptedException {
        List<Thread> all = new ArrayList<>();
        turns.lock();
        for (int i = 0; i < 6; i++) {
            all.add(start("mesher" + i, false));
            until(1, i);
        }
        all.add(start("frame", true));
        until(2, 5);
        turns.unlock();
        for (Thread t : all) t.join();
        assertEquals(List.of("mesher0", "frame"), order.subList(0, 2));
        assertEquals(7, order.size());
        assertArrayEquals(new int[] {0, 0}, turns.waiting());
    }

    @Test
    void whoHasTheTurnTakesItAgainWhileOthersWait() throws InterruptedException {
        turns.lock();
        Thread next = start("next", false);
        until(1, 0);
        Thread after = start("after", false);
        until(1, 1);
        turns.lock(); // a frame inside a frame: must not queue behind the two
        order.add("nested");
        turns.unlock();
        assertTrue(next.isAlive() && after.isAlive());
        turns.unlock();
        next.join();
        after.join();
        assertEquals(List.of("nested", "next", "after"), order);
    }
}
