package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.lang.reflect.Field;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.LastSeenMessages;
import net.minecraft.network.chat.LastSeenMessagesTracker;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.SignedMessageBody;
import net.minecraft.network.chat.SignedMessageChain;

/**
 * The client's 1.19.2 chat signing ({@code LocalPlayer.buildSignedContent}, {@code createMessageSigner}, {@code signMessage},
 * {@code ClientPacketListener.generateMessageAcknowledgements}), which a mod calls to send a chat message of its own through its own packet (an item
 * shared in chat). 1.19.3 moved signing into the connection: the message is signed by the connection's chain as {@code sendChat} signs it (plain text,
 * time, salt, the acknowledged messages), so the server checks it as any chat message.
 */
public final class ClientChat1192 {
    private ClientChat1192() {}


    private static Object read(Field[] cache, ClientPacketListener connection, String name) {
        try {
            Field f = cache[0];
            if (f == null) {
                f = ClientPacketListener.class.getDeclaredField(name);
                f.setAccessible(true);
                cache[0] = f;
            }
            return f.get(connection);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ClientPacketListener." + name + " cannot be read", e);
        }
    }

    private static final Field[] ENCODER = new Field[1];
    private static final Field[] TRACKER = new Field[1];

    /** {@code player.buildSignedContent(plain, decorated)}: the message and the component the player previewed it as (null: none). */
    public static LegacyChatMessageContent1192 buildSignedContent(LocalPlayer player, String plain, Component decorated) {
        return decorated != null ? new LegacyChatMessageContent1192(plain, decorated) : new LegacyChatMessageContent1192(plain);
    }

    /** {@code player.createMessageSigner()}: the player's id, now, a new salt. */
    public static LegacyMessageSigner1192 createMessageSigner(LocalPlayer player) {
        return LegacyMessageSigner1192.create(player.getUUID());
    }

    /**
     * {@code player.signMessage(signer, content, lastSeen)}: the plain text signed by the connection's chain (null without a chat session: an unsigned
     * message, as 1.21.1 sends one). The decoration is not signed: 1.21.1's server decorates after its check.
     */
    public static MessageSignature signMessage(LocalPlayer player, LegacyMessageSigner1192 signer, LegacyChatMessageContent1192 content, LastSeenMessages lastSeen) {
        SignedMessageChain.Encoder chain = (SignedMessageChain.Encoder) read(ENCODER, player.connection, "signedMessageEncoder");
        if (chain == null) return null;
        return chain.pack(new SignedMessageBody(content.plain(), signer.timeStamp(), signer.salt(), lastSeen));
    }

    /** {@code connection.generateMessageAcknowledgements()}: the messages the next chat message acknowledges (applied, as {@code sendChat} does). */
    public static LegacyLastSeenUpdate1192 generateMessageAcknowledgements(ClientPacketListener connection) {
        LastSeenMessagesTracker.Update update = ((LastSeenMessagesTracker) read(TRACKER, connection, "lastSeenMessages")).generateAndApplyUpdate();
        return new LegacyLastSeenUpdate1192(update.lastSeen(), update.update());
    }
}
