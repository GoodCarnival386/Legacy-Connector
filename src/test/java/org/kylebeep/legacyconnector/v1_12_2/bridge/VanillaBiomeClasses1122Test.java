package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.world.biome.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's own biomes are objects of their 1.12.2 classes, which mods ask for with instanceof; nothing else about the constants changes. */
class VanillaBiomeClasses1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static List<Biome> constants() throws IllegalAccessException {
        List<Biome> out = new ArrayList<>();
        for (var f : Biomes.class.getFields()) if (f.get(null) instanceof Biome b) out.add(b);
        assertEquals(63, out.size());
        return out;
    }

    @Test
    void everyConstantHasAClassOfItsOwn() throws Exception {
        for (Biome b : constants()) assertNotSame(Biome.class, b.getClass(), String.valueOf(b.getRegistryName()));
        assertInstanceOf(BiomePlains.class, Biomes.PLAINS);
        assertInstanceOf(BiomeTaiga.class, Biomes.REDWOOD_TAIGA);
        assertInstanceOf(BiomeForest.class, Biomes.MUTATED_BIRCH_FOREST);
        assertInstanceOf(BiomeSavanna.class, Biomes.MUTATED_SAVANNA);
        assertInstanceOf(BiomeBeach.class, Biomes.COLD_BEACH);
        assertFalse(Biomes.STONE_BEACH instanceof BiomeBeach);
        assertNotSame(Biomes.PLAINS.getBiomeClass(), Biomes.DESERT.getBiomeClass());
    }

    @Test
    void namesClimateAndNumbersStay() throws Exception {
        assertEquals("minecraft:plains", Biomes.PLAINS.getRegistryName().toString());
        assertEquals("minecraft:extreme_hills", Biomes.EXTREME_HILLS.getRegistryName().toString());
        assertEquals(1, Biome.getIdForBiome(Biomes.PLAINS));
        assertEquals(37, Biome.getIdForBiome(Biomes.MESA));
        for (Biome b : constants()) {
            assertNull(b.mcc$climateChange(), "no edit of a mod: " + b.getRegistryName());
            assertEquals(0.1F, b.getBaseHeight());
        }
        assertEquals(2.0F, Biomes.DESERT.getDefaultTemperature());
    }

    /** The lists come from the modern biome; what the class's constructor adds for a mod's biome would be there twice. */
    @Test
    void noMobIsListedTwice() throws Exception {
        assertEquals(1, count(Biomes.EXTREME_HILLS, EnumCreatureType.CREATURE, "EntityLlama"));
        assertEquals(1, count(Biomes.PLAINS, EnumCreatureType.CREATURE, "EntityHorse"));
        assertEquals(1, count(Biomes.JUNGLE, EnumCreatureType.CREATURE, "EntityParrot"));
        assertEquals(2, count(Biomes.JUNGLE, EnumCreatureType.CREATURE, "EntityChicken"), "the modern jungle has two entries of its own");
        assertEquals(1, count(Biomes.TAIGA, EnumCreatureType.CREATURE, "EntityWolf"));
        assertEquals(1, count(Biomes.HELL, EnumCreatureType.MONSTER, "EntityMagmaCube"));
        var own = new BiomeHills(BiomeHills.Type.NORMAL, new Biome.BiomeProperties("Mine"));
        assertTrue(own.getSpawnableList(EnumCreatureType.CREATURE).stream().anyMatch(e -> e.entityClass.getSimpleName().equals("EntityLlama")));
    }

    private static long count(Biome biome, EnumCreatureType type, String mob) {
        return biome.getSpawnableList(type).stream().filter(e -> e.entityClass.getSimpleName().equals(mob)).count();
    }

    @Test
    void groundAndTrees() throws Exception {
        assertSame(Blocks.SAND, Biomes.DESERT.topBlock.getBlock());
        assertSame(Blocks.SAND, new BiomeDesert(new Biome.BiomeProperties("Mine")).topBlock.getBlock());
        assertSame(Blocks.GRASS, Biomes.PLAINS.topBlock.getBlock());
        assertSame(Blocks.STONE, Biomes.STONE_BEACH.topBlock.getBlock());
        assertEquals(1, Blocks.SAND.getMetaFromState(Biomes.MESA.topBlock));
        assertSame(Blocks.MYCELIUM, Biomes.MUSHROOM_ISLAND.topBlock.getBlock());
        assertEquals(50, Biomes.JUNGLE.decorator.treesPerChunk);
        assertEquals(2, Biomes.JUNGLE_EDGE.decorator.treesPerChunk);
        for (Biome b : constants()) {
            for (int seed = 0; seed < 20; seed++) {
                assertNotNull(b.getRandomTreeFeature(new Random(seed)));
                assertNotNull(b.getRandomWorldGenForGrass(new Random(seed)));
            }
        }
    }

    /** 1.8's constructors with a number: the class names are 1.12.2's after the renames. */
    @Test
    void theOlderConstructors() {
        assertEquals(3, new BiomeHills(-1, true).decorator.treesPerChunk);
        assertEquals(2, new BiomeJungle(-1, true).decorator.treesPerChunk);
        assertEquals(7, new BiomeTaiga(-1, 2).decorator.grassPerChunk);
        assertEquals(5, new BiomeMesa(-1, false, true).decorator.treesPerChunk);
        for (Biome b : new Biome[] {new BiomeBeach(-1), new BiomeStoneBeach(-1), new BiomeRiver(-1), new BiomeMushroomIsland(-1)}) assertNotNull(b.decorator);
    }
}
