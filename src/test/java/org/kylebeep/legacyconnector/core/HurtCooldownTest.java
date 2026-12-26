package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HurtCooldownTest {
    @Test
    void onlyTheExcessCountsInsideTheWindow() {
        assertTrue(HurtCooldown.cooling(11, false));
        assertFalse(HurtCooldown.cooling(10, false));
        assertFalse(HurtCooldown.cooling(20, true));
        assertEquals(4.0F, HurtCooldown.posted(4.0F, false, 9.0F));
        assertTrue(HurtCooldown.posted(4.0F, true, 4.0F) <= 0.0F);
        assertEquals(3.0F, HurtCooldown.posted(7.0F, true, 4.0F));
        assertEquals(10.0F, HurtCooldown.back(6.0F, true, 4.0F));
        assertEquals(4.0F, HurtCooldown.back(0.0F, true, 4.0F));
        assertEquals(6.0F, HurtCooldown.back(6.0F, false, 4.0F));
    }
}
