package legacyconnector.v1_7_10.net.minecraft.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What 1.7.10's reader passed over does not make the whole text fail. */
class ChatJsonLenient1710Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static String text(String json) {
        return IChatComponent.Serializer.mcc$read(com.google.gson.JsonParser.parseString(json),
                net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY)).mcc$toModern().getString();
    }

    @Test
    void oldValuesDoNotThrow() {
        assertEquals("a", text("{\"text\":\"a\",\"color\":\"none\"}"));
        assertEquals("a7", text("{\"text\":\"a\",\"color\":\"RED\",\"extra\":[7]}"));
        assertEquals("b", text("{\"text\":\"b\",\"clickEvent\":{\"action\":\"nothing\",\"value\":\"x\"},\"hoverEvent\":{\"action\":\"show_achievement\",\"value\":\"y\"}}"));
        assertEquals("c", text("{\"text\":\"c\",\"hoverEvent\":{\"action\":\"show_item\",\"value\":\"{id:1s,Count:1b}\"}}"));
        assertEquals("", text("{\"text\":null}"));
        assertEquals("3", text("3"));
    }
}
