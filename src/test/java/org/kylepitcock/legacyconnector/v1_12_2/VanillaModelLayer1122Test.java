package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** A mod block that draws one of vanilla's own models keeps the render layer of the mod block (the modern game picks the layer by block or by model). */
class VanillaModelLayer1122Test {
    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    @Test void aVanillaModelIsWrappedWithTheBlocksLayer() {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        var id = ResourceLocation.fromNamespaceAndPath("somemod", "lit_glass");
        JsonObject variant = Assets1122.withRenderType(json("{\"model\":\"minecraft:block/glass\",\"y\":90}"), "minecraft:cutout", id, out).getAsJsonObject();
        assertEquals("somemod:block/lc1122/rt/minecraft_block_glass_cutout", variant.get("model").getAsString());
        assertEquals(90, variant.get("y").getAsInt());
        var file = out.get("assets/somemod/models/block/lc1122/rt/minecraft_block_glass_cutout.json");
        assertTrue(file != null, "wrapper model written: " + out.keySet());
        JsonObject wrapper = json(new String(file.get(), StandardCharsets.UTF_8));
        assertEquals("minecraft:block/glass", wrapper.get("parent").getAsString());
        assertEquals("minecraft:cutout", wrapper.get("render_type").getAsString());
    }

    @Test void aSolidBlockKeepsTheVanillaModelItself() {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        var id = ResourceLocation.fromNamespaceAndPath("somemod", "plain");
        JsonObject variant = Assets1122.withRenderType(json("{\"model\":\"minecraft:block/stone\"}"), null, id, out).getAsJsonObject();
        assertEquals("minecraft:block/stone", variant.get("model").getAsString());
        assertTrue(out.isEmpty());
    }
}
