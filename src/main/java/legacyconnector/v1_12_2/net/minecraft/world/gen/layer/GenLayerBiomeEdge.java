package legacyconnector.v1_12_2.net.minecraft.world.gen.layer;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;

/** Transitions between incompatible neighbours (hills edges, mesa rims, jungle edges, no swamp next to desert). */
public class GenLayerBiomeEdge extends GenLayerNeighbors {
    public GenLayerBiomeEdge(long seed, GenLayer parent) {
        super(seed, parent);
    }

    private static boolean allSame(int c, int n, int e, int w, int s) {
        return biomesEqualOrMesaPlateau(n, c) && biomesEqualOrMesaPlateau(e, c) && biomesEqualOrMesaPlateau(w, c) && biomesEqualOrMesaPlateau(s, c);
    }

    /** Whether the two may touch: the same kind, or temperatures not two steps apart. The extreme hills are temperate, so their edge biome hardly ever comes. */
    private static boolean canBeNeighbors(int a, int b) {
        if (biomesEqualOrMesaPlateau(a, b)) return true;
        Biome ba = Biome.getBiome(a);
        Biome bb = Biome.getBiome(b);
        if (ba == null || bb == null) return false;
        Biome.TempCategory ta = ba.getTempCategory();
        Biome.TempCategory tb = bb.getTempCategory();
        return ta == tb || ta == Biome.TempCategory.MEDIUM || tb == Biome.TempCategory.MEDIUM;
    }

    private static boolean any(int wanted, int n, int e, int w, int s) {
        return n == wanted || e == wanted || w == wanted || s == wanted;
    }

    @Override
    int transform(int c, int n, int e, int w, int s, int nw, int ne, int sw, int se) {
        int hills = id(Biomes.EXTREME_HILLS);
        if (biomesEqualOrMesaPlateau(c, hills)) {
            return canBeNeighbors(n, hills) && canBeNeighbors(e, hills) && canBeNeighbors(w, hills) && canBeNeighbors(s, hills) ? c : id(Biomes.EXTREME_HILLS_EDGE);
        }
        if (c == id(Biomes.MESA_ROCK) || c == id(Biomes.MESA_CLEAR_ROCK)) return allSame(c, n, e, w, s) ? c : id(Biomes.MESA);
        if (c == id(Biomes.REDWOOD_TAIGA)) return allSame(c, n, e, w, s) ? c : id(Biomes.TAIGA);
        int ice = id(Biomes.ICE_PLAINS);
        if (c == id(Biomes.DESERT)) return any(ice, n, e, w, s) ? id(Biomes.EXTREME_HILLS_WITH_TREES) : c;
        if (c == id(Biomes.SWAMPLAND)) {
            if (any(id(Biomes.DESERT), n, e, w, s) || any(id(Biomes.COLD_TAIGA), n, e, w, s) || any(ice, n, e, w, s)) return id(Biomes.PLAINS);
            return any(id(Biomes.JUNGLE), n, e, w, s) ? id(Biomes.JUNGLE_EDGE) : c;
        }
        return c;
    }
}
