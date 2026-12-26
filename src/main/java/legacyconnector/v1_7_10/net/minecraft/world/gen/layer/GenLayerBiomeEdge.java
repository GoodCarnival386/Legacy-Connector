package legacyconnector.v1_7_10.net.minecraft.world.gen.layer;

import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;

/** Transitions between incompatible neighbours (hills edges, mesa rims, jungle edges, no swamp next to desert). */
public class GenLayerBiomeEdge extends GenLayerNeighbors {
    public GenLayerBiomeEdge(long seed, GenLayer parent) {
        super(seed, parent);
    }

    private static boolean allSame(int c, int n, int e, int w, int s) {
        return compareBiomesById(n, c) && compareBiomesById(e, c) && compareBiomesById(w, c) && compareBiomesById(s, c);
    }

    /** Whether the two may touch: the same kind, or temperatures not two steps apart. The extreme hills are temperate, so their edge biome hardly ever comes. */
    private static boolean canBeNeighbors(int a, int b) {
        if (compareBiomesById(a, b)) return true;
        BiomeGenBase ba = biome(a);
        BiomeGenBase bb = biome(b);
        if (ba == null || bb == null) return false;
        BiomeGenBase.TempCategory ta = ba.getTempCategory();
        BiomeGenBase.TempCategory tb = bb.getTempCategory();
        return ta == tb || ta == BiomeGenBase.TempCategory.MEDIUM || tb == BiomeGenBase.TempCategory.MEDIUM;
    }

    private static boolean any(int wanted, int n, int e, int w, int s) {
        return n == wanted || e == wanted || w == wanted || s == wanted;
    }

    @Override
    int transform(int c, int n, int e, int w, int s, int nw, int ne, int sw, int se) {
        int hills = BiomeGenBase.extremeHills.biomeID;
        if (compareBiomesById(c, hills)) {
            return canBeNeighbors(n, hills) && canBeNeighbors(e, hills) && canBeNeighbors(w, hills) && canBeNeighbors(s, hills) ? c : BiomeGenBase.extremeHillsEdge.biomeID;
        }
        if (c == BiomeGenBase.mesaPlateau_F.biomeID || c == BiomeGenBase.mesaPlateau.biomeID) return allSame(c, n, e, w, s) ? c : BiomeGenBase.mesa.biomeID;
        if (c == BiomeGenBase.megaTaiga.biomeID) return allSame(c, n, e, w, s) ? c : BiomeGenBase.taiga.biomeID;
        int ice = BiomeGenBase.icePlains.biomeID;
        if (c == BiomeGenBase.desert.biomeID) return any(ice, n, e, w, s) ? BiomeGenBase.extremeHillsPlus.biomeID : c;
        if (c == BiomeGenBase.swampland.biomeID) {
            if (any(BiomeGenBase.desert.biomeID, n, e, w, s) || any(BiomeGenBase.coldTaiga.biomeID, n, e, w, s) || any(ice, n, e, w, s)) return BiomeGenBase.plains.biomeID;
            return any(BiomeGenBase.jungle.biomeID, n, e, w, s) ? BiomeGenBase.jungleEdge.biomeID : c;
        }
        return c;
    }
}
