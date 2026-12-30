package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.handshake;

import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLOutboundHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;

/**
 * FML per-connection dispatcher. The layer has no FML handshake; a dispatcher stands for the connection a packet arrived on: its
 * handler, and {@link #sendProxy} sends a payload back over it (to that player, or to the server from a client).
 */
public class NetworkDispatcher {
    public static final io.netty.util.AttributeKey<NetworkDispatcher> FML_DISPATCHER = io.netty.util.AttributeKey.valueOf("fml:dispatcher");

    /** Whether the connection stays inside this game (singleplayer); set with {@link #FML_DISPATCHER}. */
    public static final io.netty.util.AttributeKey<Boolean> IS_LOCAL = io.netty.util.AttributeKey.valueOf("fml:isLocal");

    /** The connection it was made for, null for one the layer made for a handler. */
    public final legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager;
    private volatile INetHandler netHandler;
    private final Side side;

    /** 1.8 to 1.12: the client end of a connection, for connections a mod makes up. It has no handler before the handshake, which the game does itself here. */
    public NetworkDispatcher(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager) {
        this.manager = manager;
        this.netHandler = null;
        this.side = Side.CLIENT;
    }

    public NetworkDispatcher(INetHandler netHandler, Side side) {
        this(null, netHandler, side);
    }

    private NetworkDispatcher(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager, INetHandler netHandler, Side side) {
        this.manager = manager;
        this.netHandler = netHandler;
        this.side = side;
    }

    /** What the other end is: with this layer (FML's handshake completed), or without. */
    public enum ConnectionType {
        MODDED,
        /** A server without FML that registered channels; the layer cannot tell it from {@link #VANILLA}. */
        BUKKIT,
        VANILLA
    }

    /** The dispatcher of a connection, made at the first question once the connection plays; null before (FML set it when the connection opened). */
    public static NetworkDispatcher get(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager) {
        var channel = manager.channel();
        return channel == null ? null : channel.attr(FML_DISPATCHER).get();
    }

    /**
     * Leaves the dispatcher of a connection that plays on its channel, once. Mods read it there themselves ({@code channel().attr(FML_DISPATCHER).get()})
     * and take a player without one for disconnected: such a mod's messages were never sent.
     */
    public static void mcc$attach(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager, io.netty.channel.Channel channel) {
        if (channel == null) return;
        var attribute = channel.attr(FML_DISPATCHER);
        if (attribute.get() != null) return;
        INetHandler handler = manager.getNetHandler();
        if (handler == null) return;
        channel.attr(IS_LOCAL).set(manager.isLocalChannel()); // first: whoever finds the dispatcher finds this too
        attribute.setIfAbsent(new NetworkDispatcher(manager, handler,
                manager.getDirection() == legacyconnector.v1_12_2.net.minecraft.network.EnumPacketDirection.SERVERBOUND ? Side.SERVER : Side.CLIENT));
    }

    /** MODDED when the other end can take the layer's mod packets; null when the connection is not known. */
    public ConnectionType getConnectionType() {
        if (manager == null) return null;
        return manager.mcc$modern().getPacketListener() instanceof net.neoforged.neoforge.common.extensions.ICommonPacketListener listener
                && listener.hasChannel(org.kylebeep.legacyconnector.core.network.LegacyPayload.TYPE) ? ConnectionType.MODDED : ConnectionType.VANILLA;
    }

    /** The connection's handler as it is now: a player who died is another object, and the connection goes on with that one. */
    public INetHandler getNetHandler() {
        if (netHandler != null && manager != null) {
            INetHandler now = manager.getNetHandler();
            if (now != null) netHandler = now;
        }
        return netHandler;
    }

    /** Sends a payload to the other end: to the player of a server's connection, else to the server. */
    public void mcc$send(org.kylebeep.legacyconnector.core.network.LegacyPayload payload) {
        INetHandler netHandler = getNetHandler();
        if (netHandler == null) { // a connection a mod made up: over that one, as sendProxy
            var connection = manager.mcc$modern();
            if (connection.isConnected()) connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(payload));
            return;
        }
        boolean player = side == Side.SERVER && netHandler instanceof legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer;
        org.kylebeep.legacyconnector.v1_12_2.bridge.FmlChannelBridge1122.send(payload,
                player ? FMLOutboundHandler.OutboundTarget.PLAYER : FMLOutboundHandler.OutboundTarget.TOSERVER,
                player ? ((legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer) netHandler).player : null);
    }

    public void sendProxy(FMLProxyPacket packet) {
        if (packet == null) return;
        INetHandler netHandler = getNetHandler();
        if (netHandler == null) { // a connection a mod made up
            packet.setTarget(Side.SERVER); // this end is the client's, whatever the packet was made for
            manager.sendPacket(packet);
            return;
        }
        if (side == Side.SERVER && netHandler instanceof legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer h) {
            org.kylebeep.legacyconnector.v1_12_2.bridge.FmlChannelBridge1122.send(packet, FMLOutboundHandler.OutboundTarget.PLAYER, h.player);
        } else {
            packet.setTarget(Side.SERVER);
            org.kylebeep.legacyconnector.v1_12_2.bridge.FmlChannelBridge1122.send(packet, FMLOutboundHandler.OutboundTarget.TOSERVER, null);
        }
    }
}
