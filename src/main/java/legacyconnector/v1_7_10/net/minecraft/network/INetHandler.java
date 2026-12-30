package legacyconnector.v1_7_10.net.minecraft.network;

/** Marker for the legacy network handlers handed to mods (FMLNetworkEvent.handler, MessageContext). */
public interface INetHandler {
    /** 1.6.4's {@code NetHandler.getPlayer()}: the player this handler belongs to (null where there is none). */
    default legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer getPlayer() {
        return null;
    }

    /** The connection ended. */
    default void onDisconnect(legacyconnector.v1_7_10.net.minecraft.util.IChatComponent reason) {
    }

    /** The connection goes from one state to another (handshake, status, login, play). */
    default void onConnectionStateTransition(EnumConnectionState from, EnumConnectionState to) {
    }

    /** One tick of the connection. */
    default void onNetworkTick() {
    }
}
