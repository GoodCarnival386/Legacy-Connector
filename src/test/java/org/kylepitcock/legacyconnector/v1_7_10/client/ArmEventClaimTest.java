package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArmEventClaimTest {
    @Test
    void onlyTheClaimedEventIsClaimed() {
        Object first = new Object(), second = new Object();
        assertFalse(ArmEventClaim.isClaimed(null));
        ArmEventClaim.claim(first);
        assertTrue(ArmEventClaim.isClaimed(first));
        assertFalse(ArmEventClaim.isClaimed(second));
        ArmEventClaim.claim(second);
        assertFalse(ArmEventClaim.isClaimed(first));
    }
}
