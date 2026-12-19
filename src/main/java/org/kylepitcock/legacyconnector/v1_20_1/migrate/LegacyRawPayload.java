package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A 1.20.1 custom payload packet's content on a channel that no 1.20.1 channel object of this game owns: a channel id and raw bytes
 * ({@code new ClientboundCustomPayloadPacket(id, buf)}). The bytes of a channel that a {@code SimpleChannel} or {@code EventNetworkChannel} owns become that
 * channel's own payload instead ({@code RawChannels.fromWire}, see {@code FacadeCompat.newClientboundPayload}), so its receiver gets them.
 * <p>
 * NeoForge 1.21.1 refuses to send a payload of a type the other side did not register ("Payload ... may not be sent"), which Forge 1.20.1 did not check, so such
 * a payload travels inside one envelope type of this layer ({@link #TYPE}, registered optional in both phases): sending never throws.
 * <p>
 * Forge 1.20.1 ended such a packet in the listener's {@code handleCustomPayload} on the game thread ({@code ensureRunningOnSameThread} entered it a second
 * time there): the client logged "Unknown custom packet identifier", the server asked {@code NetworkHooks.onCustomPayload}, which found no channel. Mods
 * read their own raw channels at those calls or at the method's head (a mixin) and cancel. {@link #handle} runs on the game thread and hands the packet
 * to the listener's {@code handleCustomPayload} once more ({@link #dispatched}), where the layer's mixins put the old calls back
 * ({@code ClientPacketListenerPayload1201Mixin}, {@code ServerPacketListenerPayload1201Mixin}).
 */
public record LegacyRawPayload(ResourceLocation id, byte[] data) implements CustomPacketPayload {
    public static final Type<LegacyRawPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("legacyconnector", "legacy_raw_payload"));

    /** Channel id, then the bytes as they are (no length prefix: the rest of the packet). */
    public static final StreamCodec<FriendlyByteBuf, LegacyRawPayload> CODEC = StreamCodec.of((buf, payload) -> {
        buf.writeResourceLocation(payload.id());
        buf.writeBytes(payload.data());
    }, buf -> {
        ResourceLocation id = buf.readResourceLocation();
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        return new LegacyRawPayload(id, bytes);
    });

    private static final Set<ResourceLocation> REPORTED = ConcurrentHashMap.newKeySet();

    @Override
    public Type<LegacyRawPayload> type() {
        return TYPE;
    }

    /** Called by the runtime on {@link RegisterPayloadHandlersEvent}. */
    public static void register(RegisterPayloadHandlersEvent event) {
        // play only: no legacyconnector payload in the configuration phase (SilentFailureChecks "network phases")
        event.registrar("1").optional().playBidirectional(TYPE, CODEC, LegacyRawPayload::handle);
    }

    /** The payload being handed to the listener a second time, on the game thread ({@link #handle}). */
    private static final ThreadLocal<LegacyRawPayload> DISPATCHING = new ThreadLocal<>();

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("LegacyConnector");

    private static void handle(LegacyRawPayload payload, IPayloadContext context) {
        DISPATCHING.set(payload);
        try {
            if (context.flow() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND
                    && context.listener() instanceof net.minecraft.network.protocol.common.ClientCommonPacketListener client) {
                client.handleCustomPayload(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(payload));
            } else if (context.flow() == net.minecraft.network.protocol.PacketFlow.SERVERBOUND
                    && context.listener() instanceof net.minecraft.network.protocol.common.ServerCommonPacketListener server) {
                server.handleCustomPayload(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(payload));
            }
        } finally {
            DISPATCHING.remove();
        }
    }

    /** True while {@link #handle} hands this payload to the listener: the packet ends there, at the call where Forge 1.20.1 ended it. */
    public static boolean dispatched(CustomPacketPayload payload) {
        return payload != null && DISPATCHING.get() == payload;
    }

    /**
     * The client's "Unknown custom packet identifier" logger: this layer's the first time a channel's packet ends there, a silent one after (Forge 1.20.1
     * logged every packet). The call is made every time: mods read their raw channels at it.
     */
    public static org.slf4j.Logger unknownChannelLogger(CustomPacketPayload payload) {
        return payload instanceof LegacyRawPayload raw && REPORTED.add(raw.id()) ? LOGGER : org.slf4j.helpers.NOPLogger.NOP_LOGGER;
    }

    /** The channel id of a raw payload ({@code ClientboundCustomPayloadPacket.getIdentifier()} of 1.20.1). */
    public static ResourceLocation idOf(CustomPacketPayload payload) {
        return payload instanceof LegacyRawPayload raw ? raw.id() : payload.type().id();
    }
}
