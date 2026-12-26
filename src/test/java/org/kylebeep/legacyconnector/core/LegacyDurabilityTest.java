package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LegacyDurabilityTest {
    @Test
    void theModernDurabilityHoldsOneUseMore() {
        assertEquals(101, LegacyDurability.modern(100));
        assertEquals(0, LegacyDurability.modern(0));
        assertEquals(Integer.MAX_VALUE, LegacyDurability.modern(Integer.MAX_VALUE));
    }
}
