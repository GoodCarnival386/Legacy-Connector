package legacyconnector.v1_7_10.net.minecraft.world.gen.layer;

import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenJungle;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenMesa;

/** Beaches, stone beaches, cold beaches and mushroom shores where land meets ocean; jungle edges and the desert around a mesa. */
public class GenLayerShore extends GenLayerNeighbors {
    public GenLayerShore(long seed, GenLayer parent) {
        super(seed, parent);
    }

    private static boolean isJungle(int id) {
        BiomeGenBase biome = biome(id);
        return biome != null && biome.getBiomeClass() == BiomeGenJungle.class;
    }

    private static boolean isJungleCompatible(int id) {
        return isJungle(id) || id == BiomeGenBase.jungleEdge.biomeID || id == BiomeGenBase.jungle.biomeID || id == BiomeGenBase.jungleHills.biomeID || id == BiomeGenBase.forest.biomeID
                || id == BiomeGenBase.taiga.biomeID || isBiomeOceanic(id);
    }

    private static boolean isMesa(int id) {
        return biome(id) instanceof BiomeGenMesa;
    }

    @Override
    int transform(int c, int n, int e, int w, int s, int nw, int ne, int sw, int se) {
        boolean oceanNear = isBiomeOceanic(n) || isBiomeOceanic(e) || isBiomeOceanic(w) || isBiomeOceanic(s);
        if (c == BiomeGenBase.mushroomIsland.biomeID) {
            int ocean = BiomeGenBase.ocean.biomeID;
            return n == ocean || e == ocean || w == ocean || s == ocean ? BiomeGenBase.mushroomIslandShore.biomeID : c;
        }
        if (isJungle(c)) {
            if (!isJungleCompatible(n) || !isJungleCompatible(e) || !isJungleCompatible(w) || !isJungleCompatible(s)) return BiomeGenBase.jungleEdge.biomeID;
            return oceanNear ? BiomeGenBase.beach.biomeID : c;
        }
        if (c == BiomeGenBase.extremeHills.biomeID || c == BiomeGenBase.extremeHillsPlus.biomeID || c == BiomeGenBase.extremeHillsEdge.biomeID) {
            return oceanNear ? BiomeGenBase.stoneBeach.biomeID : c;
        }
        BiomeGenBase biome = biome(c);
        if (biome != null && biome.getEnableSnow()) return oceanNear && !isBiomeOceanic(c) ? BiomeGenBase.coldBeach.biomeID : c;
        if (c == BiomeGenBase.mesa.biomeID || c == BiomeGenBase.mesaPlateau_F.biomeID) return oceanNear || isMesa(n) && isMesa(e) && isMesa(w) && isMesa(s) ? c : BiomeGenBase.desert.biomeID;
        if (!oceanNear || c == BiomeGenBase.ocean.biomeID || c == BiomeGenBase.deepOcean.biomeID || c == BiomeGenBase.river.biomeID || c == BiomeGenBase.swampland.biomeID) return c;
        return BiomeGenBase.beach.biomeID;
    }
}
