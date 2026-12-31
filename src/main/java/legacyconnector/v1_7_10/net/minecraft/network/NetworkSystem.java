package legacyconnector.v1_7_10.net.minecraft.network;

/**
 * The ports the server listens on (vanilla's {@code NetworkSystem}): a view of the game's own listener, so a port a mod opens (a LAN port of its
 * choice) is a real one. Without a running server there is nothing to open one on.
 */
public class NetworkSystem {
    private final net.minecraft.server.MinecraftServer mcc$server;

    private NetworkSystem(net.minecraft.server.MinecraftServer server) {
        mcc$server = server;
    }

    public static NetworkSystem mcc$of(net.minecraft.server.MinecraftServer server) {
        return new NetworkSystem(server);
    }

    private net.minecraft.server.network.ServerConnectionListener mcc$listener() {
        return mcc$server == null ? null : mcc$server.getConnection();
    }

    /** Listens on another address and port. */
    public void addLanEndpoint(java.net.InetAddress address, int port) throws java.io.IOException {
        var listener = mcc$listener();
        if (listener != null) listener.startTcpServerListener(address, port);
    }

    /** Opens a port inside this process and tells its address. */
    public java.net.SocketAddress addLocalEndpoint() {
        var listener = mcc$listener();
        return listener == null ? new java.net.InetSocketAddress(java.net.InetAddress.getLoopbackAddress(), 0) : listener.startMemoryChannel();
    }

    /** Works through what the connections have received. */
    public void networkTick() {
        var listener = mcc$listener();
        if (listener != null) listener.tick();
    }

    /** Closes all ports. */
    public void terminateEndpoints() {
        var listener = mcc$listener();
        if (listener != null) listener.stop();
    }
}
