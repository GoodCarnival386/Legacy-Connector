package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.world.gen.FlatGeneratorInfo;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.FlatWorld1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.FlatPresets1710;

/** A mod's new superflat world ({@code launchIntegratedServer} with generator options) has the layers, biome and structures of its options. */
class OldFlatWorldsTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static List<String> layers(JsonObject settings) {
        List<String> out = new ArrayList<>();
        for (var e : settings.getAsJsonArray("layers")) out.add(e.getAsJsonObject().get("height").getAsInt() + " " + e.getAsJsonObject().get("block").getAsString());
        return out;
    }

    @Test
    void numericOptionsOf1710() {
        JsonObject s = FlatPresets1710.world("2;7,2x3,35:14;2;village,mineshaft,decoration");
        assertEquals(List.of("1 minecraft:bedrock", "2 minecraft:dirt", "1 minecraft:red_wool"), layers(s));
        assertEquals("minecraft:desert", s.get("biome").getAsString());
        var read = FlatSettings.read(s, VanillaRegistries.createLookup());
        assertNotNull(read);
        assertEquals(3, read.getLayersInfo().size());
        assertTrue(read.getBiome().is(Biomes.DESERT));
        assertEquals(2, read.structureOverrides().orElseThrow().size());
    }

    @Test
    void noOptionsAreTheDefaultPreset() {
        for (JsonObject s : List.of(FlatPresets1710.world(""), FlatWorld1122.settings(""))) {
            assertEquals(List.of("1 minecraft:bedrock", "2 minecraft:dirt", "1 minecraft:grass_block"), layers(s));
            assertEquals("minecraft:plains", s.get("biome").getAsString());
            assertEquals("[\"minecraft:villages\"]", s.getAsJsonArray("structure_overrides").toString());
            assertFalse(s.get("features").getAsBoolean());
        }
    }

    @Test
    void namedOptionsOf1122() {
        JsonObject s = FlatWorld1122.settings("3;minecraft:bedrock,2*minecraft:stone:1,minecraft:grass;2;biome_1,lava_lake");
        assertEquals(List.of("1 minecraft:bedrock", "2 minecraft:granite", "1 minecraft:grass_block"), layers(s));
        assertTrue(s.getAsJsonArray("structure_overrides").toString().contains("minecraft:igloos"));
        assertTrue(s.get("lakes").getAsBoolean());
        assertNotNull(FlatSettings.read(s, VanillaRegistries.createLookup()));
    }

    @Test
    void aBiomeNobodyHasIsNotAWorld() {
        JsonObject s = FlatPresets1710.world("");
        s.addProperty("biome", "nobody:nowhere");
        var read = FlatSettings.read(s, VanillaRegistries.createLookup());
        assertTrue(read == null || read.getBiome().is(Biomes.PLAINS));
    }

    /** 1.7.10 wrote numeric ids and read the same text back. */
    @Test
    void writtenAsVersionTwo() {
        assertEquals("2;7,2x3,2;1;village", FlatGeneratorInfo.getDefaultFlatGenerator().toString());
        assertEquals("2;7,35:14;2;", FlatGeneratorInfo.createFlatGeneratorFromString("2;7,35:14;2;").toString());
    }
}
