package legacyconnector.v1_6_4.facade.net.minecraftforge.client.event;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** Forge's chat events as mods for 1.4.7 to 1.6.4 read and write them. */
class ChatEvents164Test {
    private static legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent received() {
        return new legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent(
                IChatComponent.mcc$fromModern(Component.literal("hi").withStyle(ChatFormatting.RED)));
    }

    @Test
    void in164AMessageIsJson() {
        var event = received();
        ChatMessageComponent read = ChatMessageComponent.createFromJson(ClientChatReceivedEvent.get(event, true));
        assertEquals("\u00a7chi", read.toStringWithFormatting(true));
        ClientChatReceivedEvent.set(event, ChatMessageComponent.createFromText("ho").setColor(EnumChatFormatting.BLUE).toJson(), true);
        assertEquals(Component.literal("ho").withStyle(ChatFormatting.BLUE), event.message.mcc$toModern());
    }

    @Test
    void before164ItIsTheLineAndOnlyNullChangesIt() {
        var event = received();
        assertEquals("\u00a7chi", ClientChatReceivedEvent.get(event, false));
        ClientChatReceivedEvent.set(event, "other", false);
        assertEquals("\u00a7chi", ClientChatReceivedEvent.get(event, false));
        ClientChatReceivedEvent.set(event, null, false);
        assertNull(event.message);
    }

    @Test
    void theServersLineIsTheWholeOne() {
        var event = new legacyconnector.v1_7_10.net.minecraftforge.event.ServerChatEvent(null, "hi", new ChatComponentTranslation("chat.type.text", "Steve", "hi"));
        assertEquals("<> hi", legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$line(event));
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$set$line(event, "[A] Steve: hi");
        assertEquals("[A] Steve: hi", event.component.mcc$toModern().getString());
        legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$set$component(event, ChatMessageComponent.createFromText("whole"));
        assertEquals("whole", event.component.mcc$toModern().getString());
        assertEquals("whole", legacyconnector.v1_6_4.facade.net.minecraftforge.event.ServerChatEvent.mcc$get$component(event).toString());
    }
}
