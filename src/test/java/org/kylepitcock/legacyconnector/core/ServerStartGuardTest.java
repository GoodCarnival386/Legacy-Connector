package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ServerStartGuardTest {
    @Test
    void mainReturningWithoutAServerIsAFailedStart() {
        assertTrue(ServerStartGuard.shouldExit(false), "no server thread was started: the process ends");
    }

    @Test
    void mainReturningAfterTheServerSpunUpLeavesTheServerRunning() {
        assertFalse(ServerStartGuard.shouldExit(true), "the server thread keeps the process: main returning is normal");
    }
}
