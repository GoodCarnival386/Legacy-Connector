package org.kylebeep.legacyconnector.v1_20_1.compat.framework;

import net.minecraft.network.protocol.PacketFlow;

/** Framework 0.7/0.8's {@code api.network.MessageDirection}; the 1.21.1 build uses {@link PacketFlow}. */
public enum MessageDirection {
    PLAY_SERVER_BOUND(false), PLAY_CLIENT_BOUND(true), HANDSHAKE_SERVER_BOUND(false), HANDSHAKE_CLIENT_BOUND(true);

    private final boolean client;

    MessageDirection(boolean client) {
        this.client = client;
    }

    /** Whether the client receives it. */
    public boolean isClient() {
        return client;
    }

    public boolean isServer() {
        return !client;
    }

    PacketFlow flow() {
        return client ? PacketFlow.CLIENTBOUND : PacketFlow.SERVERBOUND;
    }
}
