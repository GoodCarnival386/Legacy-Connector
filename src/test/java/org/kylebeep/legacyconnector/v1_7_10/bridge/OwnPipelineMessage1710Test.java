package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.NetworkRegistry;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.internal.FMLProxyPacket;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.IMessage;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.SimpleIndexedCodec;
import org.junit.jupiter.api.Test;

/**
 * A mod that builds its own channel around FML's codec instead of the SimpleNetworkWrapper: the message writes and reads its own bytes. With an
 * empty codec the other side got a message whose fields were never read ("config" is null on the join message, #55).
 */
class OwnPipelineMessage1710Test {
    public static class Join implements IMessage {
        String config;
        int arrows;

        public Join() {}

        @Override
        public void fromBytes(ByteBuf buf) {
            byte[] text = new byte[buf.readByte()];
            buf.readBytes(text);
            config = new String(text, java.nio.charset.StandardCharsets.UTF_8);
            arrows = buf.readShort();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            byte[] text = config.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            buf.writeByte(text.length);
            buf.writeBytes(text);
            buf.writeShort(arrows);
        }
    }

    @Test
    void theMessageArrivesWithItsFields() {
        EmbeddedChannel channel = new EmbeddedChannel(new SimpleIndexedCodec().addDiscriminator(3, Join.class));
        channel.attr(NetworkRegistry.FML_CHANNEL).set("ownpipeline");
        Join sent = new Join();
        sent.config = "spread";
        sent.arrows = 7;

        channel.writeOutbound(sent);
        FMLProxyPacket packet = channel.readOutbound();
        assertNotNull(packet);
        assertEquals("ownpipeline", packet.channel());
        assertEquals(1 + 1 + 6 + 2, packet.payload().readableBytes(), "the number of the message, then its own bytes");

        channel.writeInbound(packet);
        Join got = channel.readInbound();
        assertNotNull(got);
        assertNotSame(sent, got);
        assertEquals("spread", got.config);
        assertEquals(7, got.arrows);
        channel.finishAndReleaseAll();
    }
}
