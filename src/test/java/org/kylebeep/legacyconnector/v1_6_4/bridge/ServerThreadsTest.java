package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class ServerThreadsTest {
    @Test
    void theServersThreadIsKnownFromInsideAndOutside() throws Exception {
        GameForTests.boot();
        boolean[] inside = new boolean[1];
        Thread server = new Thread(() -> inside[0] = ServerThreads.isServerThread(Thread.currentThread()), "Server thread");
        assertTrue(ServerThreads.isServerThread(server));
        server.start();
        server.join();
        assertTrue(inside[0]);
        assertFalse(ServerThreads.isServerThread(new Thread("Render thread")));
        assertFalse(ServerThreads.isServerThread(null));
        assertFalse(ServerThreads.isServerThread("Server thread"));
    }
}
