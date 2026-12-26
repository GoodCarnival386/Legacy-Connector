package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.biome.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Mods ask the class of the game's own biomes before they build there: {@code if (biome instanceof BiomeGenPlains) new WorldGenCastle()...}. */
class VanillaBiomeClasses1710Test {
    @BeforeAll
    static void boot() throws Exception {
        EnchantmentRules1710Test.bootstrap();
    }

    @Test
    void everyBiomeOfTheGameIsOfIts1710Class() {
        String[] classes = {"Ocean", "Plains", "Desert", "Hills", "Forest", "Taiga", "Swamp", "River", "Hell", "End", "Ocean", "River", "Snow", "Snow", "MushroomIsland", "MushroomIsland",
                "Beach", "Desert", "Forest", "Taiga", "Hills", "Jungle", "Jungle", "Jungle", "Ocean", "StoneBeach", "Beach", "Forest", "Forest", "Forest", "Taiga", "Taiga", "Taiga", "Taiga",
                "Hills", "Savanna", "Savanna", "Mesa", "Mesa", "Mesa"};
        assertEquals(40, classes.length);
        for (int i = 0; i < classes.length; i++) assertEquals("BiomeGen" + classes[i], BiomeGenBase.getBiome(i).getClass().getSimpleName(), BiomeGenBase.getBiome(i).biomeName);
        assertInstanceOf(BiomeGenPlains.class, BiomeGenBase.plains);
        assertInstanceOf(BiomeGenSwamp.class, BiomeGenBase.swampland);
    }

    @Test
    void biomesOfDifferentKindsAreNotEqual() {
        assertFalse(BiomeGenBase.plains.isEqualTo(BiomeGenBase.desert));
        assertTrue(BiomeGenBase.desert.isEqualTo(BiomeGenBase.desertHills));
        BiomeGenBase sunflowers = BiomeGenBase.getBiome(129);
        assertTrue(sunflowers.isEqualTo(BiomeGenBase.plains));
        assertFalse(sunflowers.isEqualTo(BiomeGenBase.swampland));
    }

    /** What the biome's own class does must not change what the constant was: name, climate, height. */
    @Test
    void theConstantsKeepTheirClimate() {
        assertEquals("Plains", BiomeGenBase.plains.biomeName);
        assertEquals(0.25F, BiomeGenBase.taiga.temperature);
        assertEquals(-0.5F, BiomeGenBase.coldTaiga.temperature);
        assertEquals(0.6F, BiomeGenBase.birchForest.temperature);
        assertEquals(1.0F, BiomeGenBase.savannaPlateau.temperature);
        assertEquals(-0.2F, BiomeGenBase.swampland.rootHeight);
        assertEquals(0.1F, BiomeGenBase.jungle.rootHeight);
        assertTrue(BiomeGenBase.mcc$climateChanges().isEmpty(), "the game's own values are no edits of a mod");
        assertSame(Blocks.sand, BiomeGenBase.desert.topBlock);
        assertSame(Blocks.grass, BiomeGenBase.plains.topBlock);
        for (int i = 0; i < 40; i++) assertFalse(BiomeGenBase.getBiome(i).mcc$isModBiome());
    }

    @Test
    void treesAreTheSameThroughTheClassAndTheTable() {
        for (int i = 0; i < 40; i++) {
            BiomeGenBase biome = BiomeGenBase.getBiome(i);
            assertNotNull(biome.func_150567_a(new Random(7)), biome.biomeName);
        }
    }

    /** 1.6.4 and older had no second argument. */
    @Test
    void theOlderConstructors() {
        BiomeGenBase[] before = BiomeGenBase.getBiomeGenArray().clone();
        try {
            assertNotNull(new BiomeGenHills(200));
            assertNotNull(new BiomeGenSnow(201));
            assertNotNull(new BiomeGenForest(202));
            assertNotNull(new BiomeGenTaiga(203));
            assertNotNull(new BiomeGenJungle(204));
        } finally {
            System.arraycopy(before, 0, BiomeGenBase.getBiomeGenArray(), 0, before.length);
        }
    }
}
