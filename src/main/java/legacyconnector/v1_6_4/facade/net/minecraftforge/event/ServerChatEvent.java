package legacyconnector.v1_6_4.facade.net.minecraftforge.event;

import legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;

/** Facade of the 1.7.10 shim's {@code ServerChatEvent} for 1.4.7 to 1.6.4 mods: {@code line}, and the component as a {@code ChatMessageComponent}. Never instantiated. */
public final class ServerChatEvent {
    private ServerChatEvent() {}

    /** 1.4.7 and 1.5.2 {@code event.line}: the line as it will be broadcast ({@code <player> text}). */
    public static String mcc$get$line(legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent self) {
        return self.line;
    }

    public static void mcc$set$line(legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent self, String line) {
        self.mcc$line(line);
    }

    /** 1.6.4 {@code event.component}: the line as it will be broadcast ({@code <player> text}). */
    public static ChatMessageComponent mcc$get$component(legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent self) {
        return self.component == null ? null : ChatMessageComponent.mcc$of(self.component);
    }

    /** {@code event.component = c}: the whole line that is broadcast, null for none. */
    public static void mcc$set$component(legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent self, ChatMessageComponent component) {
        self.component = component == null ? null : new ChatComponentTranslation("%s", component.mcc$toLegacy());
    }
}
