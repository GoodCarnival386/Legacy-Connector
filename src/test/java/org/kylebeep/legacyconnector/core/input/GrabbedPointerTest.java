package org.kylebeep.legacyconnector.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** LWJGL 2.9.3's Mouse.poll(): a held mouse's position moves with it and is cut to the window. */
class GrabbedPointerTest {
    private final GrabbedPointer p = new GrabbedPointer();

    private void poll(double x, double y, boolean grabbed) {
        p.poll(x, y, grabbed, 800, 600);
    }

    private void at(double x, double y) {
        assertEquals(x, p.x());
        assertEquals(y, p.y());
    }

    @Test
    void aFreePointerIsWhereItIs() {
        poll(12, 34, false);
        at(12, 34);
        poll(700, 5, false);
        at(700, 5);
    }

    @Test
    void takingTheMouseMovesNothing() {
        poll(100, 200, false);
        poll(400, 300, true); // the game sets its count to the middle
        at(100, 200);
        poll(410, 295, true);
        at(110, 195);
    }

    @Test
    void aLongTurnStopsAtTheEdgeAndTurningBackLeavesItAtOnce() {
        poll(400, 300, false);
        poll(400, 300, true);
        poll(5400, -9000, true);
        at(799, 0);
        poll(5300, -8990, true);
        at(699, 10);
    }

    @Test
    void aFreedMouseIsReadAgain() {
        poll(400, 300, false);
        poll(400, 300, true);
        poll(9000, 300, true);
        poll(400, 300, false);
        at(400, 300);
    }

    @Test
    void aPositionSetWhileHeldIsReadBackAndMovesOn() {
        poll(400, 300, false);
        poll(400, 300, true);
        p.put(50, 60);
        poll(400, 300, true);
        at(50, 60);
        poll(403, 299, true);
        at(53, 59);
    }

    @Test
    void withoutClippingItGoesOn() {
        p.clip = false;
        poll(400, 300, false);
        poll(400, 300, true);
        poll(5400, 300, true);
        at(5400, 300);
    }
}
