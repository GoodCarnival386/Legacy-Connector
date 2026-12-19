package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Minecraft 1.16's {@code NarratorChatListener} (the narrator; 1.19: {@link GameNarrator}, owned by the game). Forward stage A1 renames the class
 * here; {@code INSTANCE} and {@code NO_TITLE} keep their names and the calls reach the game's narrator.
 */
public class NarratorChatListener1165 {
    public static final Component NO_TITLE = GameNarrator.NO_TITLE;
    public static final NarratorChatListener1165 INSTANCE = new NarratorChatListener1165();

    public void sayNow(String text) {
        GameNarrator narrator = Minecraft.getInstance().getNarrator();
        if (narrator != null) narrator.sayNow(text);
    }

    public void clear() {
        GameNarrator narrator = Minecraft.getInstance().getNarrator();
        if (narrator != null) narrator.clear();
    }

    /**
     * 1.16's {@code handle(type, message, sender)}: chat as chat, system messages as system messages, the action bar only when the narrator reads
     * everything (as 1.16 decided by the narrator setting).
     */
    public void handle(org.kylepitcock.legacyconnector.v1_18_2.migrate.LegacyChatType1182 type, Component message, java.util.UUID sender) {
        GameNarrator narrator = Minecraft.getInstance().getNarrator();
        if (narrator == null || type == null || message == null) return;
        switch (type) {
            case CHAT -> narrator.sayChat(message);
            case SYSTEM -> narrator.say(message);
            case GAME_INFO -> {
                if (Minecraft.getInstance().options.narrator().get() == net.minecraft.client.NarratorStatus.ALL) narrator.say(message);
            }
        }
    }

    public boolean isActive() {
        GameNarrator narrator = Minecraft.getInstance().getNarrator();
        return narrator != null && narrator.isActive();
    }
}
