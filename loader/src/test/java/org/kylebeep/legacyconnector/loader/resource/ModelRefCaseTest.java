package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ModelRefCaseTest {
    private static JsonObject fix(String json) {
        return JsonParser.parseString(new String(LegacyResourceConverter.lowercaseResourceRefs(json.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void rootParentAndTexturesAreLowerCased() {
        JsonObject o = fix("{\"parent\":\"MyMod:Block/Cube\",\"textures\":{\"all\":\"MyMod:Blocks/Stone\"}}");
        assertEquals("mymod:block/cube", o.get("parent").getAsString());
        assertEquals("mymod:blocks/stone", o.getAsJsonObject("textures").get("all").getAsString());
    }

    @Test
    void aVariantKeepsTheNameOnlyAModelLoaderCanRead() {
        String file = "{\"variants\":{\"cn3\":{\"model\":\"m:_Pipes.con(3)\"},\"cs3\":{\"model\":\"m:_pipes.con(3)#s\"},\"type=0\":[{\"model\":\"M:Plain\"}]}}";
        JsonObject variants = JsonParser.parseString(new String(LegacyResourceConverter.lowercaseResourceRefs(
                LegacyResourceConverter.keepLoaderNames(file.getBytes(StandardCharsets.UTF_8))), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("variants");
        assertEquals("m:_pipes.con_3_", variants.getAsJsonObject("cn3").get("model").getAsString());
        assertEquals("m:_Pipes.con(3)", variants.getAsJsonObject("cn3").get(LegacyResourceConverter.LEGACY_MODEL).getAsString());
        assertEquals("m:_pipes.con(3)#s", variants.getAsJsonObject("cs3").get(LegacyResourceConverter.LEGACY_MODEL).getAsString());
        assertEquals("{\"model\":\"m:plain\"}", variants.getAsJsonArray("type=0").get(0).toString());
    }

    @Test
    void filesWithoutSuchNamesStayAsTheyAre() {
        byte[] file = "{\"variants\":{\"a\":{\"model\":\"m:block/x#thick\"}}}".getBytes(StandardCharsets.UTF_8);
        org.junit.jupiter.api.Assertions.assertSame(file, LegacyResourceConverter.keepLoaderNames(file));
    }

    @Test
    void boneParentsOfNonMinecraftModelFormatsKeepTheirCase() {
        // HuajiAge's stand models (Bedrock geometry) live under models/ and name a bone as "parent"
        JsonObject o = fix("{\"geometry.model\":{\"bones\":[{\"name\":\"bikeHead\"},{\"name\":\"hb1\",\"parent\":\"bikeHead\"}]}}");
        var bones = o.getAsJsonObject("geometry.model").getAsJsonArray("bones");
        assertEquals("bikeHead", bones.get(1).getAsJsonObject().get("parent").getAsString());
    }

    @Test
    void textAfterTheModelDoesNotMatter() {
        byte[] out = LegacyResourceConverter.lowercaseResourceRefs("{\"parent\": \"Mod:block/Bed\"}w".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(com.google.gson.JsonParser.parseString("{\"parent\":\"mod:block/bed\"}"), com.google.gson.JsonParser.parseString(new String(out, java.nio.charset.StandardCharsets.UTF_8)));
    }
}
