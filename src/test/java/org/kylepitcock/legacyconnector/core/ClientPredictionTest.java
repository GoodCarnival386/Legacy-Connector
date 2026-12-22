package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Only writes the server announces to nobody are left to the client's own copy. */
class ClientPredictionTest {
    @Test
    void writesWithoutTheClientFlag() {
        assertTrue(ClientPrediction.ownCopy(0));
        assertTrue(ClientPrediction.ownCopy(1));
        assertFalse(ClientPrediction.ownCopy(2));
        assertFalse(ClientPrediction.ownCopy(3));
    }
}
