package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.time.Instant;
import java.util.BitSet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.LastSeenMessages;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import org.junit.jupiter.api.Test;

/** The 1.19.2 signed-chat stand-ins: content, preview cache, signature and acknowledgement wire forms, the chat packet. */
class Chat1192Test {
    @Test
    void contentIsDecoratedOnlyWithAnotherComponent() {
        assertFalse(new LegacyChatMessageContent1192("hi").isDecorated());
        assertTrue(new LegacyChatMessageContent1192("hi", Component.literal("hi").withStyle(s -> s.withBold(true))).isDecorated());
    }

    @Test
    void previewIsPulledOnceForItsMessage() {
        LegacyChatPreviewCache1192 cache = new LegacyChatPreviewCache1192();
        Component item = Component.literal("[Diamond]");
        cache.set("[Diamond]", item);
        assertNull(cache.pull("other"));
        assertSame(item, cache.pull("[Diamond]"));
        assertNull(cache.pull("[Diamond]"), "a preview decorates one message");
    }

    @Test
    void signatureAndUpdateRoundTrip() {
        byte[] bytes = new byte[MessageSignature.BYTES];
        bytes[7] = 42;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        Chat1192.writeSignature(new MessageSignature(bytes), buf);
        Chat1192.writeSignature(null, buf);
        BitSet acked = new BitSet();
        acked.set(3);
        new LegacyLastSeenUpdate1192(LastSeenMessages.EMPTY, new LastSeenMessages.Update(2, acked)).write(buf);
        assertArrayEquals(bytes, Chat1192.readSignature(buf).bytes());
        assertNull(Chat1192.readSignature(buf), "an unsigned message");
        LegacyLastSeenUpdate1192 back = new LegacyLastSeenUpdate1192(buf);
        assertEquals(2, back.modern().offset());
        assertEquals(acked, back.modern().acknowledged());
        assertEquals(0, buf.readableBytes());

        Instant now = Instant.now();
        ServerboundChatPacket packet = Chat1192.chatPacket("[Diamond]", now, 5L, null, true, back);
        assertEquals("[Diamond]", packet.message());
        assertEquals(now, packet.timeStamp());
        assertEquals(5L, packet.salt());
        assertSame(back.modern(), packet.lastSeenMessages());
    }
}
