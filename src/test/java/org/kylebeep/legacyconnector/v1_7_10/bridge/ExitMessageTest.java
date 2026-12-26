package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code NetworkManager.getExitMessage}: nothing while the connection is open, the reason once it has ended (1.7.10 and 1.12.2). */
class ExitMessageTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void theReasonOfTheEnd() throws ReflectiveOperationException {
        Connection connection = new Connection(PacketFlow.CLIENTBOUND);
        var old = legacyconnector.v1_7_10.net.minecraft.network.NetworkManager.mcc$of(connection);
        var newer = legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(connection);
        assertNull(old.getExitMessage());
        assertNull(newer.getExitMessage());
        Allocated.set(connection, Connection.class, "disconnectionDetails", new DisconnectionDetails(Component.literal("kicked")));
        assertEquals("kicked", old.getExitMessage().getUnformattedText());
        assertEquals("kicked", newer.getExitMessage().getUnformattedText());
    }
}
