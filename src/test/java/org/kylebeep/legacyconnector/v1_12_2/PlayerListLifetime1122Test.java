package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer;
import legacyconnector.v1_12_2.net.minecraft.server.management.PlayerList;
import org.junit.jupiter.api.Test;

class PlayerListLifetime1122Test {
    @Test
    void stoppedServerRestoresTheDefaultEvenWithoutRegisteredTickables() {
        var server = MinecraftServer.mcc$instance();
        MinecraftServer.mcc$stopped();
        var original = server.getPlayerList();
        var replacement = new PlayerList(server);
        try {
            server.setPlayerList(replacement);
            assertSame(replacement, server.getPlayerList());
        } finally {
            MinecraftServer.mcc$stopped();
        }
        assertSame(original, server.getPlayerList());
    }
}