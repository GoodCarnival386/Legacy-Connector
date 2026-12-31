package legacyconnector.v1_7_10.net.minecraft.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10 wrote the text of a hover event as {@code value}, not {@code contents}; it is read back the same. */
class HoverTextKey1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theTextIsTheValue() {
        Component c = Component.literal("a").withStyle(s -> s.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("h"))));
        String json = IChatComponent.Serializer.componentToJson(IChatComponent.mcc$fromModern(c));
        var hover = com.google.gson.JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("hoverEvent");
        assertEquals("{\"action\":\"show_text\",\"value\":\"h\"}", hover.toString());
        assertEquals(c, IChatComponent.Serializer.jsonToComponent(json).mcc$toModern());
        assertEquals("\"b\"", IChatComponent.Serializer.componentToJson(IChatComponent.mcc$fromModern(Component.literal("b"))));
    }
}
