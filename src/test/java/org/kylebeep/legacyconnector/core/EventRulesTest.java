package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EventRulesTest {
    @Test
    void aKeptInventoryPostsNoDrops() {
        assertTrue(EventRules.postsDrops(false, true, false));
        assertTrue(EventRules.postsDrops(true, false, false));
        assertFalse(EventRules.postsDrops(true, true, false));
        assertFalse(EventRules.postsDrops(true, false, true));
    }

    @Test
    void anAllowedBonemealIsUsedUpOnTheServer() {
        assertTrue(EventRules.usesBonemeal(true, false));
        assertFalse(EventRules.usesBonemeal(true, true));
        assertFalse(EventRules.usesBonemeal(false, false));
    }

    @Test
    void aPlayerJoinsAllTheSame() {
        assertTrue(EventRules.joinCancels(true, false));
        assertFalse(EventRules.joinCancels(true, true));
        assertFalse(EventRules.joinCancels(false, false));
    }
}
