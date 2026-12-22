package org.kylepitcock.legacyconnector.loader.resource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hand-written blockstates in Forge's own format, as Forge 28 (1.14.4) read them. */
class ForgeBlockstates1144Test {
    private static Map<String, byte[]> convert(String json) {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("assets/m/blockstates/b.json", json.getBytes(StandardCharsets.UTF_8));
        return ForgeBlockstates1144.convertAll(in, new DataConverter1201.Stats());
    }

    private static JsonObject json(Map<String, byte[]> files, String path) {
        assertTrue(files.containsKey(path), path + " in " + files.keySet());
        return JsonParser.parseString(new String(files.get(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonObject variants(Map<String, byte[]> files) {
        return json(files, "assets/m/blockstates/b.json").getAsJsonObject("variants");
    }

    /** The model file a blockstate entry names. */
    private static JsonObject model(Map<String, byte[]> files, JsonObject entry) {
        return json(files, "assets/m/models/" + entry.get("model").getAsString().substring(2) + ".json");
    }

    @Test
    void theValuesOfEachPropertyAreMultipliedOutOverTheDefaults() {
        Map<String, byte[]> out = convert("""
                {"forge_marker": 1, "defaults": {"model": "m:block/base", "textures": {"all": "m:block/off", "side": "m:block/side"}},
                 "variants": {"lit": {"true": {"textures": {"all": "m:block/on"}}, "false": {}}, "facing": {"north": {}, "east": {"y": 90}}}}""");
        JsonObject v = variants(out);
        assertEquals(4, v.size());
        JsonObject eastLit = v.getAsJsonObject("facing=east,lit=true");
        assertEquals(90, eastLit.get("y").getAsInt());
        JsonObject model = model(out, eastLit);
        assertEquals("m:block/base", model.get("parent").getAsString());
        assertEquals("m:block/on", model.getAsJsonObject("textures").get("all").getAsString());
        assertEquals("m:block/side", model.getAsJsonObject("textures").get("side").getAsString());
        JsonObject northLit = v.getAsJsonObject("facing=north,lit=true");
        assertFalse(northLit.has("y"));
        assertEquals(eastLit.get("model"), northLit.get("model"));   // the rotation is the blockstate's, so both share a model file
    }

    @Test
    void aFullVariantWinsOverTheProperties() {
        JsonObject v = variants(convert("""
                {"forge_marker": 1, "variants": {"a": {"x": {"model": "m:block/ax"}, "y": {"model": "m:block/ay"}}, "a=x": [{"model": "m:block/full"}]}}"""));
        assertEquals("m:block/full", v.getAsJsonObject("a=x").get("model").getAsString());
        assertEquals("m:block/ay", v.getAsJsonObject("a=y").get("model").getAsString());
    }

    @Test
    void submodelsBecomeACompositeModel() {
        Map<String, byte[]> out = convert("""
                {"forge_marker": 1, "defaults": {"model": "m:block/post", "textures": {"t": "m:block/t"}},
                 "variants": {"north": {"true": {"submodel": "m:block/arm"}, "false": {}}}}""");
        JsonObject model = model(out, variants(out).getAsJsonObject("north=true"));
        assertEquals("forge:composite", model.get("loader").getAsString());
        assertEquals(2, model.getAsJsonObject("children").size());
        JsonObject arm = model.getAsJsonObject("children").getAsJsonObject("north=true");
        assertEquals("m:block/arm", arm.get("parent").getAsString());
        assertEquals("m:block/t", arm.getAsJsonObject("textures").get("t").getAsString());
    }

    @Test
    void objFilesGetAModelInBothFormats() {
        Map<String, byte[]> forge = convert("""
                {"forge_marker": 1, "defaults": {"model": "m:thing.obj", "custom": {"flip-v": true}}, "variants": {"": [{}]}}""");
        JsonObject model = model(forge, variants(forge).getAsJsonObject(""));
        assertEquals("forge:obj", model.get("loader").getAsString());
        assertEquals("m:models/thing.obj", model.get("model").getAsString());
        assertTrue(model.get("flip-v").getAsBoolean());
        Map<String, byte[]> vanilla = convert("""
                {"variants": {"facing=east": {"model": "m:block/thing.obj", "y": 90}}}""");
        JsonObject entry = variants(vanilla).getAsJsonObject("facing=east");
        assertEquals(90, entry.get("y").getAsInt());
        assertEquals("m:models/block/thing.obj", model(vanilla, entry).get("model").getAsString());
    }

    @Test
    void theInventoryVariantIsTheItemsModel() {
        JsonObject item = json(convert("""
                {"forge_marker": 1, "defaults": {"model": "m:block/base", "transform": "forge:default-block"},
                 "variants": {"normal": [{}], "": [{}], "inventory": [{"textures": {"all": "m:block/inv"}}]}}"""), "assets/m/models/item/b.json");
        assertEquals("m:block/base", item.get("parent").getAsString());
        assertEquals("m:block/inv", item.getAsJsonObject("textures").get("all").getAsString());
        assertTrue(item.getAsJsonObject("display").has("gui"));
    }

    @Test
    void otherAndUnreadableFilesStay() {
        for (String text : new String[] {"{\"variants\": {\"\": {\"model\": \"m:block/x\"}}}", "{\"forge_marker\": 1, \"variants\": 3}", "{\"forge_marker\": 1, "}) {
            byte[] data = text.getBytes(StandardCharsets.UTF_8);
            Map<String, byte[]> in = new LinkedHashMap<>();
            in.put("assets/m/blockstates/b.json", data);
            Map<String, byte[]> out = ForgeBlockstates1144.convertAll(in, new DataConverter1201.Stats());
            assertSame(data, out.get("assets/m/blockstates/b.json"));
            assertEquals(1, out.size());
        }
    }
}
