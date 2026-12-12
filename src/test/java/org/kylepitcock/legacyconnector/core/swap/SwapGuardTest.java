package org.kylepitcock.legacyconnector.core.swap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SwapGuardTest {
    @Test
    void withoutASwapNothingIsMarked() {
        if (ClassSwaps.ACTIVE) return; // a developer run with a coremod list: the guard is live then
        Object player = new Object();
        try (var scope = SwapGuard.forward(player, SwapSlot.MOVE)) {
            assertFalse(SwapGuard.inside(player, SwapSlot.MOVE));
        }
    }

    @Test
    void slotsNameTheLegacyAndModernMethod() {
        assertTrue(SwapSlot.DISMOUNT.legacy.equals("dismountRidingEntity") && SwapSlot.DISMOUNT.modern.equals("stopRiding"));
        assertTrue(SwapSlot.RIDE.legacy.equals("updateRidden") && SwapSlot.RIDE.modern.equals("rideTick"));
    }
}
