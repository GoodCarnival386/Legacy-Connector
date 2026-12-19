package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

/**
 * The chat HUD of Minecraft 1.16-1.18.2 as mods called it (forward stage B, {@code forward/1.18.2/mc-calls.tsv}); 1.19 rebuilt chat around signed
 * messages and dropped these members:
 * <ul>
 *   <li>{@code Gui.handleChat(type, message, sender)}: handed the message to the listeners of its type (the chat for chat and system messages, the
 *       action bar for game info, the narrator) unless the sender was blocked; 1.21.1's chat listener does the same for a system message.</li>
 *   <li>{@code ChatComponent.enqueueMessage(message)}: queued a player message behind the chat delay option, which 1.19 removed; shown at once.</li>
 *   <li>{@code ChatComponent.scrollChat(double)}: took the wheel amount; 1.19 takes whole lines, and 1.18 added the amount truncated to a line.</li>
 *   <li>{@code GuiMessage.getMessage()}: the message of a chat line (a component in the chat's full list, the line's formatted text in its trimmed
 *       one); 1.19's record names it {@code content()}.</li>
 * </ul>
 */
public final class ChatHud1182 {
    private ChatHud1182() {}

    public static void handleChat(Gui gui, LegacyChatType1182 type, Component message, UUID sender) {
        Minecraft mc = Minecraft.getInstance();
        if (sender != null && !Util.NIL_UUID.equals(sender) && mc.getPlayerSocialManager().shouldHideMessageFrom(sender)) return;
        mc.getChatListener().handleSystemMessage(message, type == LegacyChatType1182.GAME_INFO);
    }

    public static void enqueueMessage(ChatComponent chat, Component message) {
        chat.addMessage(message);
    }

    public static void scrollChat(ChatComponent chat, double amount) {
        chat.scrollChat((int) amount);
    }

    /** The receiver is typed {@code Object}: the trimmed list holds {@code GuiMessage.Line}s, which a 1.18 mod read as {@code GuiMessage}s too. */
    public static Object getMessage(Object line) {
        if (line instanceof GuiMessage m) return m.content();
        if (line instanceof GuiMessage.Line l) return l.content();
        return null;
    }
}
