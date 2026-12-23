package org.kylepitcock.legacyconnector.v1_18_2.client;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.ChatHud1182;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.LegacyChatType1182;

/**
 * 1.18.2's {@code StandardChatListener}: the step that put a message into the chat window, told the message's type and sender. 1.21.1's {@code ChatListener}
 * does this itself; {@link #around} runs {@link #handle} there, so mods' hooks of it see each message.
 */
public class StandardChatListener1182 {
    private static StandardChatListener1182 instance;
    /** 1.21.1's own adding of the message being handled, or null when a mod calls {@link #handle} itself. */
    private static Runnable pending;

    private final Minecraft minecraft;

    public StandardChatListener1182(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    public void handle(LegacyChatType1182 type, Component message, UUID sender) {
        Runnable add = pending;
        pending = null;
        if (add != null) add.run();
        else if (type != LegacyChatType1182.CHAT) this.minecraft.gui.getChat().addMessage(message);
        else ChatHud1182.enqueueMessage(this.minecraft.gui.getChat(), message);
    }

    public static void around(LegacyChatType1182 type, Component message, UUID sender, Runnable add) {
        if (instance == null) instance = new StandardChatListener1182(Minecraft.getInstance());
        pending = add;
        try {
            instance.handle(type, message, sender);
        } finally {
            pending = null;
        }
    }
}
