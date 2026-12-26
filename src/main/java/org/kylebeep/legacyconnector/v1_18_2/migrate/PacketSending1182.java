package org.kylebeep.legacyconnector.v1_18_2.migrate;

import io.netty.util.concurrent.GenericFutureListener;
import io.netty.util.concurrent.ImmediateEventExecutor;
import io.netty.util.concurrent.SucceededFuture;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** {@code send(packet, listener)} with netty's listener, as until 1.19: it is told once the packet is written. */
public final class PacketSending1182 {
    private PacketSending1182() {}

    public static void send(ServerGamePacketListenerImpl connection, Packet<?> packet, GenericFutureListener<?> listener) {
        connection.send(packet, told(listener));
    }

    public static void send(Connection connection, Packet<?> packet, GenericFutureListener<?> listener) {
        connection.send(packet, told(listener));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static PacketSendListener told(GenericFutureListener listener) {
        return listener == null ? null : PacketSendListener.thenRun(() -> {
            try {
                listener.operationComplete(new SucceededFuture<>(ImmediateEventExecutor.INSTANCE, null));
            } catch (Exception e) {
                throw new IllegalStateException("A mod's packet send listener failed", e);
            }
        });
    }
}
