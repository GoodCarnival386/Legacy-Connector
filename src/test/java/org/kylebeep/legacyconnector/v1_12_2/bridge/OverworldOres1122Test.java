package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.Collections;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeFeature;
import testmod1122.OreDecorator1122;

/** A mod's overworld biome has the modern ores: its decorator's own ore pass makes only what the mod changed. */
class OverworldOres1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    @Test
    void onlyTheModsOwnVeinsComeOnTop() {
        var decorator = new OreDecorator1122();
        LegacyBiomeFeature.decorating(() -> {
            decorator.ores();
            return null;
        });
        assertEquals(0, Collections.frequency(decorator.veins, "coal"));
        assertEquals(20, Collections.frequency(decorator.veins, "emerald for iron"));
        assertEquals(2, Collections.frequency(decorator.veins, "gold in sand"));
    }

    @Test
    void aModsOwnDimensionGetsThemAll() {
        var decorator = new OreDecorator1122();
        decorator.ores();
        assertEquals(20, Collections.frequency(decorator.veins, "coal"));
        assertEquals(20, Collections.frequency(decorator.veins, "emerald for iron"));
        assertEquals(2, Collections.frequency(decorator.veins, "gold in sand"));
    }

    @Test
    void theBiomeListsNothingItsDecoratorMakes() {
        for (String analog : new String[] {"plains", "desert", "swamp", "windswept_hills"}) {
            var json = new JsonObject();
            LegacyBiomes1122.inheritAnalog(json, analog, true);
            String features = json.get("features").toString();
            for (String made : new String[] {"disk_", "flower", "mushroom", "sugar_cane", "pumpkin", "cactus", "dead_bush", "waterlily", "trees", "patch_grass"}) {
                assertFalse(features.contains(made), analog + " lists " + made);
            }
            for (String kept : new String[] {"ore_coal_upper", "ore_iron_middle", "spring_water", "monster_room", "legacyconnector:legacy_biome"}) {
                assertTrue(features.contains(kept), analog + " lists no " + kept);
            }
            var dry = new JsonObject();
            LegacyBiomes1122.inheritAnalog(dry, analog, false);
            assertFalse(dry.toString().contains("spring_"));
        }
    }
}
