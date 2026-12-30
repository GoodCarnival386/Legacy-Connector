package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.TreeSet;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraftforge.common.BiomeDictionary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What Forge 1.7.10 takes a biome for that nobody registered. */
class BiomeGuess1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Set<String> guess(int trees, float heat, float rain, float base, float variation, legacyconnector.v1_7_10.net.minecraft.block.Block top) {
        var biome = new BiomeGenBase(200, false) { };
        biome.theBiomeDecorator.treesPerChunk = trees;
        biome.temperature = heat;
        biome.rainfall = rain;
        biome.rootHeight = base;
        biome.heightVariation = variation;
        biome.topBlock = top;
        var names = new TreeSet<String>();
        for (var type : BiomeDictionary.getTypesForBiome(biome)) names.add(type.name());
        return names;
    }

    @Test
    void theGuessFollowsTreesHeatRainHeightsAndGround() {
        assertEquals(Set.of("FOREST", "DENSE"), guess(10, 0.7F, 0.8F, 0.1F, 0.2F, Blocks.grass));
        assertEquals(Set.of("FOREST", "CONIFEROUS", "DENSE"), guess(10, 0.2F, 0.8F, 0.1F, 0.2F, Blocks.grass));
        assertEquals(Set.of("JUNGLE", "WET", "HOT", "DENSE"), guess(50, 0.95F, 0.9F, 0.1F, 0.2F, Blocks.grass));
        assertEquals(Set.of("PLAINS", "SPARSE", "HOT", "DRY", "SAVANNA"), guess(1, 1.2F, 0.0F, 0.125F, 0.05F, Blocks.grass));
        assertEquals(Set.of("PLAINS", "HOT", "DRY", "SANDY"), guess(-1, 2.0F, 0.0F, 0.125F, 0.05F, Blocks.sand));
        assertEquals(Set.of("WET", "SWAMP", "SPARSE"), guess(2, 0.8F, 0.9F, -0.2F, 0.1F, Blocks.grass));
        assertEquals(Set.of("PLAINS", "OCEAN"), guess(-1, 0.5F, 0.5F, -1.0F, 0.1F, Blocks.grass));
        assertEquals(Set.of("HILLS"), guess(0, 0.5F, 0.3F, 1.0F, 0.5F, Blocks.grass));
        assertEquals(Set.of("MOUNTAIN"), guess(0, 0.5F, 0.3F, 1.0F, 1.5F, Blocks.grass));
        assertEquals(Set.of("PLAINS", "MUSHROOM"), guess(-1, 0.5F, 0.5F, 0.2F, 0.3F, Blocks.mycelium));
    }

    /** Forge kept a list for each type: a mod that draws one of them with the world's seed must find them in the same order in every start. */
    @Test
    void theBiomesOfATypeComeInTheOrderTheyGotIt() {
        var made = new java.util.ArrayList<BiomeGenBase>();
        for (int i = 0; i < 24; i++) made.add(new BiomeGenBase(210, false) { });
        for (var biome : made) BiomeDictionary.registerBiomeType(biome, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.registerBiomeType(made.get(3), BiomeDictionary.Type.MAGICAL, BiomeDictionary.Type.SPOOKY);
        var got = new java.util.ArrayList<>(java.util.List.of(BiomeDictionary.getBiomesForType(BiomeDictionary.Type.MAGICAL)));
        got.retainAll(made);
        assertEquals(made, got);
    }
}
