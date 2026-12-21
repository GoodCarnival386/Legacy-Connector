package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

/**
 * 1.18.2's {@code ClientboundChatPacket(message, type, sender)} (1.19 split chat into signed player chat and system messages): a mod's own packet is a
 * system message, shown above the hotbar for the game-info type, as before (forward/1.18.2/mc-calls.tsv).
 */
public final class ChatPacket1182 {
    private ChatPacket1182() {}

    public static ClientboundSystemChatPacket chatPacket(Component message, LegacyChatType1182 type, UUID sender) {
        return new ClientboundSystemChatPacket(message, type == LegacyChatType1182.GAME_INFO);
    }

    /**
     * {@code ClientPacketListener.handleChat(packet)} with such a packet: a mod showing a message locally as if the server had sent it (a library's
     * "send to own chat"). The packet is a system message now, so the game's system-message handler shows it (chat, or above the hotbar).
     */
    public static void handleChat(net.minecraft.client.multiplayer.ClientPacketListener listener, ClientboundSystemChatPacket packet) {
        listener.handleSystemChat(packet);
    }
}
