package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.core.NameMappings.Entry;
import org.kylepitcock.legacyconnector.core.NameMappings.Kind;

class NameMappingsTest {
    @AfterEach
    void forget() {
        for (Kind k : Kind.values()) NameMappings.configureForTest(k, null);
    }

    // ------------------------------------------------------------------ parsing (all kinds share it)

    @Test
    void defaultExpandsToTheShippedDimensionList() {
        List<Entry> entries = NameMappings.parse(Kind.DIMENSION, "default");
        assertEquals(NameMappings.shipped(Kind.DIMENSION).size(), entries.size());
        assertTrue(entries.contains(new Entry("lotr", "100", "middle_earth")));
        assertTrue(entries.contains(new Entry("alfheim", "-105", "alfheim")));
    }

    @Test
    void aLaterEntryReplacesTheSameModAndKey() {
        List<Entry> entries = NameMappings.parse(Kind.DIMENSION, "default, LOTR:100:Arda, mymod:-7:deep");
        assertTrue(entries.contains(new Entry("lotr", "100", "arda")));
        assertFalse(entries.contains(new Entry("lotr", "100", "middle_earth")));
        assertTrue(entries.contains(new Entry("mymod", "-7", "deep")));
        assertEquals(NameMappings.shipped(Kind.DIMENSION).size() + 1, entries.size());
    }

    @Test
    void noneAndBadEntries() {
        assertTrue(NameMappings.parse(Kind.DIMENSION, "default, none").isEmpty());
        assertTrue(NameMappings.parse(Kind.BIOME, "").isEmpty());
        // dimensions: no id, a non-numeric id, an invalid name, the reserved dim_ prefix, no mod
        assertTrue(NameMappings.parse(Kind.DIMENSION, "lotr:middle_earth, lotr:x:y, lotr:100:Bad Name, lotr:100:dim_100, :100:x").isEmpty());
        // biomes and blocks take a legacy name as the key too
        assertEquals(List.of(new Entry("candycraftmod", "candy plains", "candy_plains")),
                NameMappings.parse(Kind.BIOME, "candycraftmod:Candy Plains:candy_plains"));
        assertEquals(List.of(new Entry("candycraftmod", "b3", "marshmallow_planks")),
                NameMappings.parse(Kind.BLOCK_ITEM, "CandyCraftMod:B3:marshmallow_planks"));
    }

    @Test
    void everyShippedNameIsValidAndUnique() {
        for (Kind kind : Kind.values()) {
            var seen = new HashSet<String>();
            for (Entry e : NameMappings.shipped(kind)) {
                assertTrue(ResourceLocation.isValidPath(e.name()), e.name());
                assertTrue(seen.add(e.mod() + ":" + e.name()), "duplicate name " + e);
                assertTrue(seen.add(e.mod() + "#" + e.legacy()), "duplicate key " + e);
            }
        }
    }

    // ------------------------------------------------------------------ lookup, ids and aliases

    @Test
    void lookupIsPerModAndTakesEitherModIdOrKeyForm() {
        NameMappings.configureForTest(Kind.BIOME, "moda:40:alpha_hills, modb:40:beta_hills, modb:Frost Lake:frost_lake");
        assertEquals("alpha_hills", NameMappings.name(Kind.BIOME, "ModA", null, 40));
        assertEquals("beta_hills", NameMappings.name(Kind.BIOME, null, "modb", 40)); // the same number, another mod
        assertEquals("frost_lake", NameMappings.name(Kind.BIOME, null, "modb", 12, "Frost Lake")); // any of the keys
        assertNull(NameMappings.name(Kind.BIOME, "modc", "modc", 40));
    }

    @Test
    void aRenamedIdKeepsItsDerivedIdAsAnAlias() {
        NameMappings.configureForTest(Kind.BLOCK_ITEM, "candycraftmod:b3:marshmallow_planks");
        var derived = ResourceLocation.fromNamespaceAndPath("candycraftmod", "b3");
        var mapped = NameMappings.mapped(Kind.BLOCK_ITEM, derived, "CandyCraftMod", "b3");
        assertEquals(ResourceLocation.fromNamespaceAndPath("candycraftmod", "marshmallow_planks"), mapped);
        assertEquals(mapped, NameMappings.aliases(Kind.BLOCK_ITEM).get(derived));
        assertEquals(derived, NameMappings.derived(Kind.BLOCK_ITEM, mapped));
        // unlisted content keeps its derived id and gets no alias
        var other = ResourceLocation.fromNamespaceAndPath("candycraftmod", "b4");
        assertSame(other, NameMappings.mapped(Kind.BLOCK_ITEM, other, "CandyCraftMod", "b4"));
        assertFalse(NameMappings.aliases(Kind.BLOCK_ITEM).containsKey(other));
    }

    @Test
    void subtypesTakeTheirOwnNameOrFollowTheBase() {
        NameMappings.configureForTest(Kind.BLOCK_ITEM, "candycraftmod:b3:marshmallow_planks, candycraftmod:b3_1:dark_marshmallow_planks");
        var base = NameMappings.mapped(Kind.BLOCK_ITEM, ResourceLocation.fromNamespaceAndPath("candycraftmod", "b3"), null, "b3");
        assertSame(base, NameMappings.subtype(Kind.BLOCK_ITEM, base, 0, null));
        // listed: its own name; the derived subtype id is the alias
        var dark = NameMappings.subtype(Kind.BLOCK_ITEM, base, 1, null);
        assertEquals(ResourceLocation.fromNamespaceAndPath("candycraftmod", "dark_marshmallow_planks"), dark);
        assertEquals(dark, NameMappings.aliases(Kind.BLOCK_ITEM).get(ResourceLocation.fromNamespaceAndPath("candycraftmod", "b3_1")));
        // not listed: the base's name with the suffix, the old b3_2 aliased
        var two = NameMappings.subtype(Kind.BLOCK_ITEM, base, 2, null);
        assertEquals(ResourceLocation.fromNamespaceAndPath("candycraftmod", "marshmallow_planks_2"), two);
        assertEquals(two, NameMappings.aliases(Kind.BLOCK_ITEM).get(ResourceLocation.fromNamespaceAndPath("candycraftmod", "b3_2")));
    }

    @Test
    void namesOffKeepsTheDerivedIds() {
        NameMappings.configureForTest(Kind.BLOCK_ITEM, "none");
        var derived = ResourceLocation.fromNamespaceAndPath("candycraftmod", "b3");
        assertSame(derived, NameMappings.mapped(Kind.BLOCK_ITEM, derived, null, "b3"));
        assertEquals(ResourceLocation.fromNamespaceAndPath("candycraftmod", "b3_1"), NameMappings.subtype(Kind.BLOCK_ITEM, derived, 1, null));
        assertTrue(NameMappings.aliases(Kind.BLOCK_ITEM).isEmpty());
    }

    // ------------------------------------------------------------------ the resolved table

    @Test
    void theResolvedTableListsSourcesAndIsWritten(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        NameMappings.configureForTest(Kind.BIOME, "default, moda:40:alpha_hills");
        assertEquals("config", NameMappings.source(Kind.BIOME, "moda", null, 40));
        assertEquals("derived", NameMappings.source(Kind.BIOME, "moda", null, 41));
        assertEquals("list", NameMappings.source(Kind.DIMENSION, "lotr", null, 100));
        NameMappings.mapped(Kind.BIOME, ResourceLocation.fromNamespaceAndPath("moda", "hills"), null, 40, "Hills");
        NameMappings.mapped(Kind.BIOME, ResourceLocation.fromNamespaceAndPath("moda", "flats"), null, 41, "Flats");
        NameMappings.mapped(Kind.BIOME, ResourceLocation.fromNamespaceAndPath("moda", "deep"), null, 9, "Deep");
        var rows = NameMappings.resolved(Kind.BIOME);
        assertArrayEquals(new String[] {"moda", "9", "moda:deep", "derived"}, rows.get(0)); // numbers sorted numerically
        assertArrayEquals(new String[] {"moda", "40", "moda:alpha_hills", "config"}, rows.get(1));
        assertArrayEquals(new String[] {"moda", "41", "moda:flats", "derived"}, rows.get(2));
        var file = dir.resolve("legacyconnector").resolve("names.txt");
        NameMappings.writeResolved(file);
        String text = java.nio.file.Files.readString(file);
        assertTrue(text.contains("[biome] 3"), text);
        assertTrue(text.matches("(?s).*moda\\s+40\\s+moda:alpha_hills\\s+config.*"), text);
    }

    @Test
    void legacyNamesBecomeReadablePaths() {
        assertEquals("warp_ward", NameMappings.readablePath("potion.warpWard", "potion."));
        assertEquals("radiation_sickness", NameMappings.readablePath("Radiation Sickness", "potion."));
        assertEquals("self-sacrifice", NameMappings.readablePath("potion.Self-Sacrifice", "potion."));
        assertEquals("tank", NameMappings.readablePath("potion.tank", "potion."));
        assertEquals("beer", NameMappings.readablePath("botania.potion.beer", "potion."));
        assertEquals("drink_poison", NameMappings.readablePath("lotr.drink_poison", "potion."));
        assertEquals("drink_poison", NameMappings.readablePath("potion.lotr.drinkPoison", "potion."));
        assertEquals("quicksilver", NameMappings.readablePath("§o§quicksilver§r", "potion."));
        assertNull(NameMappings.readablePath("  ", "potion."));
        assertNull(NameMappings.readablePath("potion.", "potion."));
    }
}
