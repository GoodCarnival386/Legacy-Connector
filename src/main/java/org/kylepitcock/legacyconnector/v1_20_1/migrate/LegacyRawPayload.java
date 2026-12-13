package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * A 1.20.1 custom payload packet's content: a channel id and raw bytes ({@code new ClientboundCustomPayloadPacket(id, buf)}). 1.21.1 only knows typed payloads,
 * so the facade wraps the old pair into this carrier; {@link #getIdentifier} and {@link #getData} of the packet read it back. The codec writes the bytes
 * as they are (no length prefix), the way the 1.20.1 packet did; the receiving side must have the channel registered to decode them.
 */
public record LegacyRawPayload(ResourceLocation id, byte[] data) implements CustomPacketPayload {
    @Override
    public Type<LegacyRawPayload> type() {
        return new Type<>(id);
    }

    /** Codec for a channel id: reads everything that is left of the packet. */
    public static StreamCodec<ByteBuf, LegacyRawPayload> codec(ResourceLocation id) {
        return StreamCodec.of((buf, payload) -> buf.writeBytes(payload.data()), buf -> {
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return new LegacyRawPayload(id, bytes);
        });
    }
}
