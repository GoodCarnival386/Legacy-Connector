package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hand-written model files shaped like those of Forge 1.16.5 to 1.19.2 jars that use Forge's own model loaders. */
class ForgeModelOptionsTest {
    private static JsonObject json(byte[] data) {
        return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void forge36OptionsGetNeoForgesNamesAndTheOldShadingDefault() {
        byte[] out = ForgeModelOptions.convert("""
                {"loader": "forge:obj", "model": "m:models/block/pipe.obj", "flip-v": true, "detectCullableFaces": false,
                 "materialLibraryOverride": "m:models/block/pipe_alt.mtl", "textures": {"particle": "m:block/pipe"}}""".getBytes(StandardCharsets.UTF_8), true);
        JsonObject m = json(out);
        assertTrue(m.get("flip_v").getAsBoolean());
        assertFalse(m.get("automatic_culling").getAsBoolean());
        assertEquals("m:models/block/pipe_alt.mtl", m.get("mtl_override").getAsString());
        assertFalse(m.get("shade_quads").getAsBoolean());   // Forge 36's diffuseLighting defaulted to false, NeoForge's shade_quads to true
        assertFalse(m.has("flip-v"));
        assertEquals("m:block/pipe", m.getAsJsonObject("textures").get("particle").getAsString());
    }

    @Test
    void anExplicitDiffuseLightingIsKept() {
        JsonObject m = json(ForgeModelOptions.convert("""
                {"loader": "forge:obj", "model": "m:models/item/gun.obj", "diffuseLighting": true}""".getBytes(StandardCharsets.UTF_8), true));
        assertTrue(m.get("shade_quads").getAsBoolean());
        assertFalse(m.has("diffuseLighting"));
    }

    @Test
    void objModelsNestedInAnotherLoaderAreConverted() {
        JsonObject m = json(ForgeModelOptions.convert("""
                {"loader": "m:layered", "layers": {"solid": {"loader": "forge:obj", "model": "m:models/block/a.obj", "flip-v": true}}}"""
                .getBytes(StandardCharsets.UTF_8), true));
        JsonObject inner = m.getAsJsonObject("layers").getAsJsonObject("solid");
        assertTrue(inner.get("flip_v").getAsBoolean());
        assertEquals("m:layered", m.get("loader").getAsString());
    }

    @Test
    void otherModelsAreLeftAsTheyAre() {
        byte[] plain = """
                {"parent": "block/cube_all", "textures": {"all": "m:block/stone"}}""".getBytes(StandardCharsets.UTF_8);
        assertSame(plain, ForgeModelOptions.convert(plain, true));
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("assets/m/models/block/stone.json", plain);
        in.put("assets/m/models/block/pipe.json", """
                {"loader": "forge:obj", "model": "m:models/block/pipe.obj"}""".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> out = ForgeModelOptions.convertAll(in, stats, true);
        assertSame(plain, out.get("assets/m/models/block/stone.json"));
        assertEquals(1, stats.total());
    }

    private static JsonObject converted(String text, boolean unshaded) {
        return json(ForgeModelOptions.convert(text.getBytes(StandardCharsets.UTF_8), unshaded));
    }

    /** Forge 1.19.2 took the old names too, but shaded by default; and an old name won over a new one. */
    @Test
    void a1192ModelKeepsItsShading() {
        JsonObject m = converted("""
                {"loader": "forge:obj", "model": "m:models/block/a.obj", "flip-v": true, "flip_v": false}""", false);
        assertTrue(m.get("flip_v").getAsBoolean());
        assertFalse(m.has("shade_quads"));
    }

    /** The shape of a two-layer block: a solid and a glass part, each an OBJ model of its own. */
    @Test
    void bothPartsOfAMultiLayerModelAreConverted() {
        JsonObject m = converted("""
                {"loader": "forge:multi-layer", "layers": {
                 "solid": {"loader": "forge:obj", "model": "m:a.obj", "detectCullableFaces": false, "flip-v": true},
                 "translucent": {"loader": "forge:obj", "model": "m:glass.obj", "detectCullableFaces": false, "flip-v": true}}}""", true);
        for (String layer : new String[] {"solid", "translucent"}) {
            JsonObject part = m.getAsJsonObject("layers").getAsJsonObject(layer);
            assertTrue(part.get("flip_v").getAsBoolean(), layer);
            assertFalse(part.get("automatic_culling").getAsBoolean(), layer);
        }
    }

    @Test
    void bucketOptionsGetTodaysNames() {
        JsonObject m = converted("""
                {"loader": "forge:bucket", "fluid": "m:gas", "flipGas": true, "coverIsMask": false, "applyFluidLuminosity": false}""", true);
        assertTrue(m.get("flip_gas").getAsBoolean());
        assertFalse(m.get("cover_is_mask").getAsBoolean());
        assertFalse(m.get("apply_fluid_luminosity").getAsBoolean());
        assertFalse(m.has("flipGas"));
    }

    @Test
    void fullbrightLayersGetFullLight() {
        JsonObject m = converted("""
                {"loader": "forge:item-layers", "textures": {"layer0": "m:a", "layer1": "m:b"}, "fullbright_layers": [1]}""", true);
        JsonObject layers = m.getAsJsonObject("neoforge_data").getAsJsonObject("layers");
        assertEquals(java.util.Set.of("1"), layers.keySet());
        assertEquals(15, layers.getAsJsonObject("1").get("block_light").getAsInt());
        assertEquals(15, layers.getAsJsonObject("1").get("sky_light").getAsInt());
        assertFalse(m.has("fullbright_layers"));
    }

    @Test
    void theHandsOfAPerspectiveModelGetTodaysNames() {
        JsonObject m = converted("""
                {"loader": "forge:separate-perspective", "base": {"parent": "m:item/a"}, "perspectives": {
                 "first_person_left_hand": {"parent": "m:item/b"}, "third_person_right_hand": {"parent": "m:item/c"}, "gui": {"parent": "m:item/d"}}}""", true);
        assertEquals(java.util.Set.of("firstperson_lefthand", "thirdperson_righthand", "gui"), m.getAsJsonObject("perspectives").keySet());
    }

    @Test
    void a1192ModelWithTheOldHandsKeepsThem() {
        // Forge 1.19.2 asked for firstperson_lefthand only: such a model showed its base in the hand
        JsonObject m = converted("""
                {"loader": "forge:separate_transforms", "base": {"parent": "m:item/a"}, "perspectives": {
                 "first_person_left_hand": {"parent": "m:item/b"}, "firstperson_righthand": {"parent": "m:item/c"}}}""", false);
        assertEquals(java.util.Set.of("first_person_left_hand", "firstperson_righthand"), m.getAsJsonObject("perspectives").keySet());
    }
}
