package legacyconnector.v1_7_10.net.minecraft.network.status;

import legacyconnector.v1_7_10.net.minecraft.network.INetHandler;
import legacyconnector.v1_7_10.net.minecraft.network.status.server.S00PacketServerInfo;
import legacyconnector.v1_7_10.net.minecraft.network.status.server.S01PacketPong;

/** The answers of a server a mod asks for its status (see {@code NetworkManager.provideLanClient}). */
public interface INetHandlerStatusClient extends INetHandler {
    void handleServerInfo(S00PacketServerInfo info);

    void handlePong(S01PacketPong pong);
}
