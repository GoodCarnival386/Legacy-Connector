package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A removed legacy projectile gets exactly one more tick on the client, and never stays when it does not tick (#151). */
class LateProjectileRemovalTest {
    @Test
    void oneMoreTick() {
        assertFalse(LateProjectileRemoval.due(7, 7, 1));
        assertTrue(LateProjectileRemoval.due(7, 8, 1));
    }

    @Test
    void anEntityThatDoesNotTickIsRemovedAnyway() {
        assertFalse(LateProjectileRemoval.due(7, 7, LateProjectileRemoval.LIMIT - 1));
        assertTrue(LateProjectileRemoval.due(7, 7, LateProjectileRemoval.LIMIT));
    }
}
