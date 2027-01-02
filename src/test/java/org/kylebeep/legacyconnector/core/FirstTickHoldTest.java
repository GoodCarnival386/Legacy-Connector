package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FirstTickHoldTest {
    @Test
    void newLandBesideLandOnItsWayWaits() {
        assertEquals(1, FirstTickHold.next(0, 0, () -> true));
        assertEquals(FirstTickHold.STARTED, FirstTickHold.next(1, 0, () -> false));
    }

    @Test
    void visitedLandAStartedOneAndTheLimitTick() {
        assertEquals(FirstTickHold.STARTED, FirstTickHold.next(0, FirstTickHold.NEW_LAND, () -> true));
        assertEquals(FirstTickHold.STARTED, FirstTickHold.next(FirstTickHold.STARTED, 0, () -> true));
        assertEquals(FirstTickHold.STARTED, FirstTickHold.next(FirstTickHold.MAX_TICKS, 0, () -> true));
    }
}
