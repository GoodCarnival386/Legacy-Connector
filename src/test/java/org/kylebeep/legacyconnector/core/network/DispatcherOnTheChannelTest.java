package org.kylebeep.legacyconnector.core.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * Mods read a player's dispatcher off the connection's channel ({@code netManager.channel().attr(NetworkDispatcher.FML_DISPATCHER).get()}), where FML
 * left it when the connection opened, and send nothing to a player who has none.
 */
class DispatcherOnTheChannelTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Connection connection() throws ReflectiveOperationException {
        return connection(false);
    }

    private static Connection connection(boolean insideTheGame) throws ReflectiveOperationException {
        var connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override
            public boolean isMemoryConnection() {
                return insideTheGame;
            }
        };
        var channel = Connection.class.getDeclaredField("channel");
        channel.setAccessible(true);
        channel.set(connection, new EmbeddedChannel());
        return connection;
    }

    private static legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer handler() {
        return reason -> { };
    }

    @Test
    void aModFindsItThereOn1122() throws ReflectiveOperationException {
        var key = legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.handshake.NetworkDispatcher.FML_DISPATCHER;
        var manager = legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(connection());
        assertNull(manager.channel().attr(key).get(), "no handler yet: the connection does not play");
        var handler = handler();
        manager.setNetHandler(handler);

        var found = manager.channel().attr(key).get();

        assertNotNull(found, "the dispatcher on the channel");
        assertSame(handler, found.getNetHandler());
        assertSame(found, manager.channel().attr(key).get(), "one for the whole connection");
        assertSame(found, legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.handshake.NetworkDispatcher.get(manager));
    }

    @Test
    void itFollowsTheHandlerOfThePlayerWhoCameBack() throws ReflectiveOperationException {
        var manager = legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(connection());
        manager.setNetHandler(handler());
        var dispatcher = legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.handshake.NetworkDispatcher.get(manager);
        var after = handler();
        manager.setNetHandler(after);

        assertSame(after, dispatcher.getNetHandler());
    }

    @Test
    void aModFindsItThereOn1710() throws ReflectiveOperationException {
        var key = legacyconnector.v1_7_10.cpw.mods.fml.common.network.handshake.NetworkDispatcher.FML_DISPATCHER;
        var manager = legacyconnector.v1_7_10.net.minecraft.network.NetworkManager.mcc$of(connection());

        var found = manager.channel().attr(key).get();

        assertNotNull(found, "the dispatcher on the channel");
        assertEquals(legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side.SERVER, found.mcc$side());
        assertSame(found, legacyconnector.v1_7_10.cpw.mods.fml.common.network.handshake.NetworkDispatcher.get(manager));
    }

    /** FML's constructor set it beside the dispatcher; a mod reads it off the channel without asking for the dispatcher first. */
    @Test
    void theChannelSaysWhetherItStaysInsideTheGame() throws ReflectiveOperationException {
        for (boolean inside : new boolean[] {true, false}) {
            var newer = legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(connection(inside));
            newer.setNetHandler(handler());
            assertEquals(inside, newer.channel().attr(legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.handshake.NetworkDispatcher.IS_LOCAL).get(), "1.12.2");
            var older = legacyconnector.v1_7_10.net.minecraft.network.NetworkManager.mcc$of(connection(inside));
            assertEquals(inside, older.channel().attr(legacyconnector.v1_7_10.cpw.mods.fml.common.network.handshake.NetworkDispatcher.IS_LOCAL).get(), "1.7.10");
        }
    }
}
