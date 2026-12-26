package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClickHandTest {
    @Test
    void theHandOfThisTicksClick() {
        Object player = new Object();
        assertFalse(ClickHand.offHand(player, 5, false));
        ClickHand.clicked(player, 5, false);
        ClickHand.clicked(player, 5, true);
        assertTrue(ClickHand.offHand(player, 5, false));
        assertFalse(ClickHand.offHand(player, 6, false));
    }
}
