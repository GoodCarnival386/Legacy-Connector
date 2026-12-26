package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EmptyHandClicksTest {
    @Test
    void theAirClickFollowsOnlyAnEmptyMainHandThatDidNothing() {
        assertTrue(EmptyHandClicks.wentOn(true, true, false, false));
        assertFalse(EmptyHandClicks.wentOn(false, true, false, false));
        assertFalse(EmptyHandClicks.wentOn(true, false, false, false));
        assertFalse(EmptyHandClicks.wentOn(true, true, true, false));
        assertFalse(EmptyHandClicks.wentOn(true, true, false, true));
    }
}
