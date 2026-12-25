package org.kylebeep.legacyconnector.core.network;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;

/** A clientbound message with nobody to go to is nothing, as on the old loaders: no server in this game, no player, no entity. */
class LegacyServerSendsTest {
    @Test
    void sendingToNobodyIsNothing() {
        var payload = new LegacyPayload("1.7.10", "channel", 0, new byte[0]);
        assertDoesNotThrow(() -> LegacyServerSends.toAll(payload));
        assertDoesNotThrow(() -> LegacyServerSends.toPlayer(null, payload));
        assertDoesNotThrow(() -> LegacyServerSends.toTracking(null, payload, true));
    }
}
