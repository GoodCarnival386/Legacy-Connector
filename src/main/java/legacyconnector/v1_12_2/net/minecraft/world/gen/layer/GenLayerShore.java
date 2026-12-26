package legacyconnector.v1_12_2.net.minecraft.world.gen.layer;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeJungle;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeMesa;

/** Beaches, stone beaches, cold beaches and mushroom shores where land meets ocean; jungle edges and the desert around a mesa. */
public class GenLayerShore extends GenLayerNeighbors {
    public GenLayerShore(long seed, GenLayer parent) {
        super(seed, parent);
    }

    private static boolean isJungle(int id) {
        Biome biome = Biome.getBiome(id);
        return biome != null && biome.getBiomeClass() == BiomeJungle.class;
    }

    private static boolean isJungleCompatible(int id) {
        return isJungle(id) || id == id(Biomes.JUNGLE_EDGE) || id == id(Biomes.JUNGLE) || id == id(Biomes.JUNGLE_HILLS) || id == id(Biomes.FOREST)
                || id == id(Biomes.TAIGA) || isBiomeOceanic(id);
    }

    private static boolean isMesa(int id) {
        return Biome.getBiome(id) instanceof BiomeMesa;
    }

    @Override
    int transform(int c, int n, int e, int w, int s, int nw, int ne, int sw, int se) {
        boolean oceanNear = isBiomeOceanic(n) || isBiomeOceanic(e) || isBiomeOceanic(w) || isBiomeOceanic(s);
        if (c == id(Biomes.MUSHROOM_ISLAND)) {
            int ocean = id(Biomes.OCEAN);
            return n == ocean || e == ocean || w == ocean || s == ocean ? id(Biomes.MUSHROOM_ISLAND_SHORE) : c;
        }
        if (isJungle(c)) {
            if (!isJungleCompatible(n) || !isJungleCompatible(e) || !isJungleCompatible(w) || !isJungleCompatible(s)) return id(Biomes.JUNGLE_EDGE);
            return oceanNear ? id(Biomes.BEACH) : c;
        }
        if (c == id(Biomes.EXTREME_HILLS) || c == id(Biomes.EXTREME_HILLS_WITH_TREES) || c == id(Biomes.EXTREME_HILLS_EDGE)) {
            return oceanNear ? id(Biomes.STONE_BEACH) : c;
        }
        Biome biome = Biome.getBiome(c);
        if (biome != null && biome.isSnowyBiome()) return oceanNear && !isBiomeOceanic(c) ? id(Biomes.COLD_BEACH) : c;
        if (c == id(Biomes.MESA) || c == id(Biomes.MESA_ROCK)) return oceanNear || isMesa(n) && isMesa(e) && isMesa(w) && isMesa(s) ? c : id(Biomes.DESERT);
        if (!oceanNear || c == id(Biomes.OCEAN) || c == id(Biomes.DEEP_OCEAN) || c == id(Biomes.RIVER) || c == id(Biomes.SWAMPLAND)) return c;
        return id(Biomes.BEACH);
    }
}
