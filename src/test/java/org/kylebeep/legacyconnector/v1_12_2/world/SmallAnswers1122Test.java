package org.kylebeep.legacyconnector.v1_12_2.world;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Questions that had one answer for every asker. */
class SmallAnswers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aCustomizedWorldOfOneBiome() {
        var desert = new BiomeProvider(1L, WorldType.CUSTOMIZED, "{\"fixedBiome\":2}");
        assertTrue(desert.isFixedBiome());
        assertSame(Biome.getBiomeForId(2), desert.getFixedBiome());
        var mixed = new BiomeProvider(1L, WorldType.CUSTOMIZED, "{\"seaLevel\":50}");
        assertFalse(mixed.isFixedBiome());
        assertNull(mixed.getFixedBiome());
        assertFalse(new BiomeProvider(1L, WorldType.DEFAULT, "").isFixedBiome());
    }

    @Test
    void onlyTheSearchTabHasASearchBar() {
        assertTrue(CreativeTabs.SEARCH.hasSearchBar());
        assertFalse(CreativeTabs.MISC.hasSearchBar());
    }
}
