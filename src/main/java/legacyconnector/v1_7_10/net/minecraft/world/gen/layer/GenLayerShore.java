package legacyconnector.v1_7_10.net.minecraft.world.gen.layer;

import java.util.function.IntBinaryOperator;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenJungle;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenMesa;

/** Beaches, stone beaches, cold beaches and mushroom shores where land meets ocean; jungle edges and the desert around a mesa. */
public class GenLayerShore extends GenLayerNeighbors {
    /** What a library mod that replaced this layer makes of a shore: the biome's id and the planned shore's to the id placed. Null without one. */
    public static volatile IntBinaryOperator mcc$shoreHook;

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
            return n == ocean || e == ocean || w == ocean || s == ocean ? shore(c, BiomeGenBase.mushroomIslandShore) : c;
        }
        if (isJungle(c)) {
            if (!isJungleCompatible(n) || !isJungleCompatible(e) || !isJungleCompatible(w) || !isJungleCompatible(s)) return BiomeGenBase.jungleEdge.biomeID;
            return oceanNear ? shore(c, BiomeGenBase.beach) : c;
        }
        if (c == BiomeGenBase.extremeHills.biomeID || c == BiomeGenBase.extremeHillsPlus.biomeID || c == BiomeGenBase.extremeHillsEdge.biomeID) {
            return oceanNear ? shore(c, BiomeGenBase.stoneBeach) : c;
        }
        BiomeGenBase biome = biome(c);
        if (biome != null && biome.getEnableSnow()) return oceanNear && !isBiomeOceanic(c) ? shore(c, BiomeGenBase.coldBeach) : c;
        if (c == BiomeGenBase.mesa.biomeID || c == BiomeGenBase.mesaPlateau_F.biomeID) return oceanNear || isMesa(n) && isMesa(e) && isMesa(w) && isMesa(s) ? c : BiomeGenBase.desert.biomeID;
        if (!oceanNear || c == BiomeGenBase.ocean.biomeID || c == BiomeGenBase.deepOcean.biomeID || c == BiomeGenBase.river.biomeID || c == BiomeGenBase.swampland.biomeID) return c;
        return shore(c, BiomeGenBase.beach);
    }

    /** What this layer makes of the biome where it meets the ocean on one side. */
    public static int mcc$at(int biome) {
        return new GenLayerShore(1000L, null).transform(biome, BiomeGenBase.ocean.biomeID, biome, biome, biome, biome, biome, biome, biome);
    }

    private static int shore(int biome, BiomeGenBase planned) {
        IntBinaryOperator hook = mcc$shoreHook;
        return hook == null ? planned.biomeID : hook.applyAsInt(biome, planned.biomeID);
    }
}
