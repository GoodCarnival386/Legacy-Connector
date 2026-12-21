package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import io.netty.buffer.ByteBuf;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.GameProtocols;

/**
 * A vanilla packet written into and read from a mod's own buffer by its 1.19.2/1.20.1 id ({@code ConnectionProtocol.getProtocolForPacket},
 * {@code getPacketId}, {@code createPacket}, {@code Packet.write}: a network field type that carries a vanilla packet inside a mod packet). Since 1.20.5
 * packets have no numeric id table and no {@code write}: the game protocol's codec writes the packet with its own id, and reads it back. The id the mod
 * writes before it is a placeholder (0) the mod's reader skips the same way.
 */
public final class VanillaPackets1201 {
    private static final Map<Object, ProtocolInfo<?>> PROTOCOLS = new ConcurrentHashMap<>();

    private VanillaPackets1201() {}

    /** {@code ConnectionProtocol.getProtocolForPacket(packet)}: a mod carries play packets. */
    public static ConnectionProtocol protocolOf(Packet<?> packet) {
        return ConnectionProtocol.PLAY;
    }

    /** {@code protocol.getPacketId(flow, packet)}: the placeholder id (the codec writes the real one). */
    public static Integer packetId(ConnectionProtocol protocol, PacketFlow flow, Packet<?> packet) {
        return 0;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ProtocolInfo<?> play(PacketFlow flow) {
        RegistryAccess registries = MigrateContext.registries();
        return PROTOCOLS.computeIfAbsent(java.util.List.of(flow, registries), k -> (flow == PacketFlow.CLIENTBOUND ? GameProtocols.CLIENTBOUND_TEMPLATE
                : GameProtocols.SERVERBOUND_TEMPLATE).bind(RegistryFriendlyByteBuf.decorator(registries)));
    }

    /** {@code packet.write(buf)}: the packet with its play-protocol codec (its id first); a packet class of a mod's own runs its own {@code write}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void write(Packet<?> packet, FriendlyByteBuf buf) {
        PacketFlow flow = packet.type().flow();
        try {
            ((ProtocolInfo) play(flow)).codec().encode((ByteBuf) buf, packet);
            return;
        } catch (RuntimeException notPlay) {
            try {
                Method own = packet.getClass().getMethod("write", FriendlyByteBuf.class);
                own.invoke(packet, buf);
            } catch (ReflectiveOperationException e) {
                throw notPlay;
            }
        }
    }

    /** {@code protocol.createPacket(flow, id, buf)}: read back with the play-protocol codec (the id it wrote). */
    public static Packet<?> createPacket(ConnectionProtocol protocol, PacketFlow flow, int id, FriendlyByteBuf buf) {
        return (Packet<?>) play(flow).codec().decode(buf);
    }
}
