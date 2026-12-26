package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

/** The packs a mod keeps inside its jar are converted like the jar's own data (#774: the dimension type of a built-in overrides pack stopped the world). */
class JarPacksTest {
    private static final String META = "{\"pack\":{\"pack_format\":15,\"description\":\"d\"}}";
    private static final String DIMENSION = "{\"ambient_light\":0.0,\"height\":320,\"min_y\":0,\"infiniburn\":\"#minecraft:infiniburn_overworld\","
            + "\"monster_spawn_block_light_limit\":0,\"monster_spawn_light_level\":{\"type\":\"minecraft:uniform\",\"value\":{\"max_inclusive\":7,\"min_inclusive\":0}}}";

    private static byte[] b(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static JsonObject json(byte[] data) {
        return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void flat(byte[] dimension) {
        JsonObject light = json(dimension).getAsJsonObject("monster_spawn_light_level");
        assertFalse(light.has("value"), light.toString());
        assertEquals(7, light.get("max_inclusive").getAsInt());
    }

    @Test
    void aPackFolderIsConvertedInItsPlace() {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("pack.mcmeta", b(META));
        in.put("data/m/recipes/a.json", b("{\"type\":\"other:x\"}"));
        in.put("packs/overrides/pack.mcmeta", b(META));
        in.put("packs/overrides/data/other/dimension_type/sky.json", b(DIMENSION));
        in.put("packs/overrides/data/other/tags/blocks/a.json", b("{\"values\":[]}"));
        in.put("resourcepacks/undescribed/data/other/dimension_type/sky.json", b(DIMENSION));
        in.put("data/m/datapacks/option/pack.mcmeta", b(META));
        in.put("data/m/datapacks/option/data/other/dimension_type/sky.json", b(DIMENSION));
        Map<String, byte[]> out = DataConverter1201.convertJar(in, new DataConverter1201.Stats());
        assertTrue(out.containsKey("data/m/recipe/a.json"), out.keySet().toString());
        flat(out.get("packs/overrides/data/other/dimension_type/sky.json"));
        flat(out.get("resourcepacks/undescribed/data/other/dimension_type/sky.json"));
        flat(out.get("data/m/datapacks/option/data/other/dimension_type/sky.json"));
        assertTrue(out.containsKey("packs/overrides/data/other/tags/block/a.json"), out.keySet().toString());
        assertEquals(48, json(out.get("packs/overrides/pack.mcmeta")).getAsJsonObject("pack").get("pack_format").getAsInt());
    }

    @Test
    void overlaysOfTheJarAndOtherFilesAreNoPacks() {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("pack.mcmeta", b("{\"pack\":{\"pack_format\":15},\"overlays\":{\"entries\":[{\"formats\":[15,15],\"directory\":\"ov_15\"}]}}"));
        in.put("ov_15/data/m/recipes/a.json", b("{}"));
        in.put("p/pack.mcmeta", b(META));
        in.put("p/ov/data/m/recipes/a.json", b("{}"));
        in.put("META-INF/data/m/recipes/a.json", b("{}"));
        in.put("empty/pack.mcmeta", b(META));
        assertEquals(List.of("p"), JarPacks.roots(in));
        assertTrue(DataConverter1201.convertJar(in, new DataConverter1201.Stats()).containsKey("data/m/recipe/a.json"), "the overlay goes into the jar's own pack");
    }

    @Test
    void aZippedPackIsConvertedAndOtherZipsKeepTheirBytes() throws Exception {
        byte[] pack = zip(Map.of("pack.mcmeta", META, "data/other/dimension_type/sky.json", DIMENSION));
        byte[] other = zip(Map.of("data/other/dimension_type/sky.json", DIMENSION));
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("resources/patch.zip", pack);
        in.put("assets/m/structures/house.zip", other);
        in.put("broken.zip", b("no zip"));
        Map<String, byte[]> out = DataConverter1201.convertJar(in, new DataConverter1201.Stats());
        assertArrayEquals(other, out.get("assets/m/structures/house.zip"));
        assertArrayEquals(b("no zip"), out.get("broken.zip"));
        boolean found = false;
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(out.get("resources/patch.zip")))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (!e.getName().equals("data/other/dimension_type/sky.json")) continue;
                flat(z.readAllBytes());
                found = true;
            }
        }
        assertTrue(found);
    }

    /** 1.20.1 took an exclusion zone it could not read as absent (an optional field), so the structures were placed; 1.21.1 refuses the whole set. */
    @Test
    void anExclusionZoneWithoutAStructureSetGoes() {
        String set = "{\"placement\":{\"type\":\"minecraft:random_spread\",\"exclusion_zone\":%s,\"salt\":1,\"separation\":8,\"spacing\":20},\"structures\":[]}";
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("data/m/worldgen/structure_set/a.json", b(set.formatted("{\"chunk_count\":16,\"structures\":\"#m:avoid\"}")));
        in.put("data/m/worldgen/structure_set/b.json", b(set.formatted("{\"chunk_count\":10,\"other_set\":\"minecraft:villages\"}")));
        Map<String, byte[]> out = DataConverter1201.convertJar(in, new DataConverter1201.Stats());
        JsonObject a = json(out.get("data/m/worldgen/structure_set/a.json")).getAsJsonObject("placement");
        assertFalse(a.has("exclusion_zone"), a.toString());
        assertEquals(20, a.get("spacing").getAsInt());
        assertEquals("minecraft:villages", json(out.get("data/m/worldgen/structure_set/b.json")).getAsJsonObject("placement")
                .getAsJsonObject("exclusion_zone").get("other_set").getAsString());
    }

    private static byte[] zip(Map<String, String> files) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (var e : files.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(b(e.getValue()));
                out.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
}
