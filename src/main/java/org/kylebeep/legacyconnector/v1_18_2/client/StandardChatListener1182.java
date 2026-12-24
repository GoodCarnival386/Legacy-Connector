package org.kylebeep.legacyconnector.v1_18_2.client;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_18_2.migrate.ChatHud1182;
import org.kylebeep.legacyconnector.v1_18_2.migrate.LegacyChatType1182;

/**
 * 1.18.2's {@code StandardChatListener}: the step that put a message into the chat window, told the message's type and sender. 1.21.1's {@code ChatListener}
 * does this itself; {@link #around} runs {@link #handle} there, so mods' hooks of it see each message.
 */
public class StandardChatListener1182 {
    private static StandardChatListener1182 instance;
    /** 1.21.1's own adding of the message being handled (with its signature and tag), or null when a mod calls {@link #handle} itself. */
    private static Consumer<Component> pending;
    /** The same, from {@link #handle}'s call into the chat until the chat takes it ({@link #adding}). */
    private static Consumer<Component> adding;

    private final Minecraft minecraft;

    public StandardChatListener1182(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    public void handle(LegacyChatType1182 type, Component message, UUID sender) {
        Consumer<Component> add = pending;
        pending = null;
        adding = add;
        try {
            if (type != LegacyChatType1182.CHAT) this.minecraft.gui.getChat().addMessage(message);
            else ChatHud1182.enqueueMessage(this.minecraft.gui.getChat(), message);
        } finally {
            adding = null;
        }
    }

    /**
     * For the two chat methods {@link #handle} calls: whether the message it was asked to add goes through 1.21.1's own adding, which has run then. The
     * message is the one the chat was given, so a hook's change of it counts.
     */
    public static boolean adding(Component message) {
        Consumer<Component> add = adding;
        if (add == null) return false;
        adding = null; // add calls the chat's method again
        add.accept(message);
        return true;
    }

    public static void around(LegacyChatType1182 type, Component message, UUID sender, Consumer<Component> add) {
        if (instance == null) instance = new StandardChatListener1182(Minecraft.getInstance());
        pending = add;
        try {
            instance.handle(type, message, sender);
        } finally {
            pending = null;
        }
    }
}
