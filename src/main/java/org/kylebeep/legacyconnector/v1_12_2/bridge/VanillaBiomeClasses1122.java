package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.world.biome.*;

/** The class each of 1.12.2's own biomes was an object of: mods ask {@code biome instanceof BiomePlains}. */
final class VanillaBiomeClasses1122 {
    private VanillaBiomeClasses1122() {}

    /** The biome of the constant {@code Biomes.<field>}. */
    static Biome create(String field, Biome.BiomeProperties p) {
        return switch (field) {
            case "OCEAN", "DEFAULT", "DEEP_OCEAN", "FROZEN_OCEAN" -> new BiomeOcean(p);
            case "PLAINS" -> new BiomePlains(false, p);
            case "MUTATED_PLAINS" -> new BiomePlains(true, p);
            case "DESERT", "DESERT_HILLS", "MUTATED_DESERT" -> new BiomeDesert(p);
            case "EXTREME_HILLS" -> new BiomeHills(BiomeHills.Type.NORMAL, p);
            case "EXTREME_HILLS_EDGE", "EXTREME_HILLS_WITH_TREES" -> new BiomeHills(BiomeHills.Type.EXTRA_TREES, p);
            case "MUTATED_EXTREME_HILLS", "MUTATED_EXTREME_HILLS_WITH_TREES" -> new BiomeHills(BiomeHills.Type.MUTATED, p);
            case "FOREST", "FOREST_HILLS" -> new BiomeForest(BiomeForest.Type.NORMAL, p);
            case "MUTATED_FOREST" -> new BiomeForest(BiomeForest.Type.FLOWER, p);
            case "BIRCH_FOREST", "BIRCH_FOREST_HILLS" -> new BiomeForest(BiomeForest.Type.BIRCH, p);
            case "MUTATED_BIRCH_FOREST", "MUTATED_BIRCH_FOREST_HILLS" -> new BiomeForestMutated(p);
            case "ROOFED_FOREST", "MUTATED_ROOFED_FOREST" -> new BiomeForest(BiomeForest.Type.ROOFED, p);
            case "TAIGA", "TAIGA_HILLS", "COLD_TAIGA", "COLD_TAIGA_HILLS", "MUTATED_TAIGA", "MUTATED_TAIGA_COLD" -> new BiomeTaiga(BiomeTaiga.Type.NORMAL, p);
            case "REDWOOD_TAIGA", "REDWOOD_TAIGA_HILLS" -> new BiomeTaiga(BiomeTaiga.Type.MEGA, p);
            case "MUTATED_REDWOOD_TAIGA", "MUTATED_REDWOOD_TAIGA_HILLS" -> new BiomeTaiga(BiomeTaiga.Type.MEGA_SPRUCE, p);
            case "SWAMPLAND", "MUTATED_SWAMPLAND" -> new BiomeSwamp(p);
            case "RIVER", "FROZEN_RIVER" -> new BiomeRiver(p);
            case "HELL" -> new BiomeHell(p);
            case "SKY" -> new BiomeEnd(p);
            case "VOID" -> new BiomeVoid(p);
            case "ICE_PLAINS", "ICE_MOUNTAINS" -> new BiomeSnow(false, p);
            case "MUTATED_ICE_FLATS" -> new BiomeSnow(true, p);
            case "MUSHROOM_ISLAND", "MUSHROOM_ISLAND_SHORE" -> new BiomeMushroomIsland(p);
            case "BEACH", "COLD_BEACH" -> new BiomeBeach(p);
            case "STONE_BEACH" -> new BiomeStoneBeach(p);
            case "JUNGLE", "JUNGLE_HILLS", "MUTATED_JUNGLE" -> new BiomeJungle(false, p);
            case "JUNGLE_EDGE", "MUTATED_JUNGLE_EDGE" -> new BiomeJungle(true, p);
            case "SAVANNA", "SAVANNA_PLATEAU" -> new BiomeSavanna(p);
            case "MUTATED_SAVANNA", "MUTATED_SAVANNA_ROCK" -> new BiomeSavannaMutated(p);
            case "MESA", "MESA_CLEAR_ROCK", "MUTATED_MESA_CLEAR_ROCK" -> new BiomeMesa(false, false, p);
            case "MESA_ROCK", "MUTATED_MESA_ROCK" -> new BiomeMesa(false, true, p);
            case "MUTATED_MESA" -> new BiomeMesa(true, false, p);
            default -> new Biome(p);
        };
    }
}
