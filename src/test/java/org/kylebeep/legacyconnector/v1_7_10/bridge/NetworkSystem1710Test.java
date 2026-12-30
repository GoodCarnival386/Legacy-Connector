package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.network.ServerConnectionListener;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A port a 1.7.10 mod opens on the server's network system (a LAN port of the player's choice) takes connections. */
class NetworkSystem1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anOpenedPortListens() throws Exception {
        InetAddress here = InetAddress.getLoopbackAddress();
        int port;
        try (var free = new ServerSocket(0, 1, here)) {
            port = free.getLocalPort();
        }
        var modern = Allocated.of(GameTestServer.class);
        var listener = new ServerConnectionListener(modern);
        Allocated.set(modern, net.minecraft.server.MinecraftServer.class, "connection", listener);
        try {
            MinecraftServer.mcc$wrap(modern).getNetworkSystem().addLanEndpoint(here, port);
            try (var socket = new Socket(here, port)) {
                assertEquals(port, socket.getPort());
            }
        } finally {
            listener.stop();
        }
    }

    @Test
    void withoutAServerNothingHappens() {
        var none = new MinecraftServer(null, null).getNetworkSystem();
        assertDoesNotThrow(() -> none.addLanEndpoint(InetAddress.getLoopbackAddress(), 0));
        assertDoesNotThrow(none::networkTick);
        assertDoesNotThrow(none::terminateEndpoints);
    }
}
