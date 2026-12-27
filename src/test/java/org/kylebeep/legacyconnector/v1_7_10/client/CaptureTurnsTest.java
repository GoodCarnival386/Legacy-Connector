package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void onlyTheThreadWithTheTurnHoldsIt() throws InterruptedException {
        assertEquals(false, turns.held());
        turns.lock();
        assertTrue(turns.held());
        boolean[] other = {true};
        Thread t = new Thread(() -> other[0] = turns.held());
        t.start();
        t.join();
        assertEquals(false, other[0]);
        turns.unlock();
        assertEquals(false, turns.held());
    }

    @Test
    void aFrameWaitsForTheBlockBeingDrawnAndForNoOther() throws InterruptedException {
        List<Thread> all = new ArrayList<>();
        turns.lock();
        for (int i = 0; i < 6; i++) {
            all.add(start("mesher" + i, false));
            until(0, i + 1);
        }
        all.add(start("frame", true));
        until(1, 6);
        turns.unlock();
        for (Thread t : all) t.join();
        assertEquals("frame", order.get(0));
        assertEquals(7, order.size());
        assertArrayEquals(new int[] {0, 0}, turns.waiting());
    }

    @Test
    void whoHasTheTurnTakesItAgainWhileOthersWait() throws InterruptedException {
        turns.lock();
        Thread mesher = start("mesher", false);
        until(0, 1);
        Thread frame = start("frame", true);
        until(1, 1);
        turns.lock(); // a frame inside a frame: must not queue behind the two
        order.add("nested");
        turns.unlock();
        assertEquals(List.of("nested"), List.copyOf(order));
        assertTrue(mesher.isAlive() && frame.isAlive());
        turns.unlock();
        mesher.join();
        frame.join();
        assertEquals(List.of("nested", "frame", "mesher"), order);
    }

    @Test
    void onlyWhoHasTheTurnMayGiveItBack() throws InterruptedException {
        assertThrows(IllegalMonitorStateException.class, turns::unlock);
        turns.lock();
        List<Throwable> thrown = Collections.synchronizedList(new ArrayList<>());
        Thread other = new Thread(() -> {
            try {
                turns.unlock();
            } catch (IllegalMonitorStateException e) {
                thrown.add(e);
            }
        });
        other.start();
        other.join();
        assertEquals(1, thrown.size());
        turns.unlock();
    }

    /** Eight meshers and a frame on one unguarded counter: never two at a time, nobody is left waiting. */
    @Test
    void manyThreadsNeverShareATurnAndAllFinish() throws InterruptedException {
        int[] count = new int[2];
        List<Thread> all = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            boolean render = i == 0;
            Thread t = new Thread(() -> {
                RENDER.set(render);
                for (int n = 0; n < 20_000; n++) {
                    turns.lock();
                    try {
                        if (++count[1] != 1) order.add("two at a time");
                        turns.lock();
                        count[0]++;
                        turns.unlock();
                        count[1]--;
                    } finally {
                        turns.unlock();
                    }
                }
            });
            t.setDaemon(true);
            all.add(t);
            t.start();
        }
        for (Thread t : all) t.join();
        assertEquals(List.of(), order);
        assertEquals(180_000, count[0]);
        assertArrayEquals(new int[] {0, 0}, turns.waiting());
    }
}
