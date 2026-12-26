package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.locale.Language;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.pack.GeneratedTranslations;

/** Biomes and spawn eggs under the keys modern lists ask for. */
class OwnNamesTest {
    @org.junit.jupiter.api.BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aBiomeShowsTheNameOfItsModsLangFileElseItsOwn() {
        assertEquals("example.biome.farMountains.name", LegacyLang.biomeKeys("example", "farMountains").get(0));
        assertEquals("Far Mountains", LegacyLang.biomeWords("farMountains"));
        assertEquals("Edge of the World", LegacyLang.biomeWords("Edge of the World"));
        LegacyLang.biomeName("example", "nearhills", "nearHills");
        assertEquals("Near Hills", GeneratedTranslations.get("en_US", "biome.example.nearhills"));
        GeneratedTranslations.putBundled("en_US", "example.biome.farHills.name", "Hills of the Far North");
        LegacyLang.biomeName("example", "farhills", "farHills");
        assertNull(GeneratedTranslations.get("en_US", "biome.example.farhills"), "left to the mod's text in each language");
    }

    @Test
    void aComputedNameAnswersOnlyItsKeyAndNeverItself() {
        LegacyLang.computed("item.example.thing_spawn_egg", () -> "Thing Spawn Egg");
        LegacyLang.computed("item.example.loop", () -> LegacyLang.lookup(Language.getInstance(), "item.example.loop"));
        assertEquals("Thing Spawn Egg", LegacyLang.lookup(Language.getInstance(), "item.example.thing_spawn_egg"));
        assertNull(LegacyLang.lookup(Language.getInstance(), "item.example.loop"));
    }
}
