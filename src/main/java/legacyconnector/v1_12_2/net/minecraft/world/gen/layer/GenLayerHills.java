package legacyconnector.v1_12_2.net.minecraft.world.gen.layer;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;

/**
 * Where the river noise says so, a biome becomes its mutated variant (Sunflower Plains, Flower Forest, Ice Spikes, ...); elsewhere one in three becomes its
 * hills variant (a mutated hills variant on the noise lines), kept only inside the biome.
 */
public class GenLayerHills extends GenLayer {
    /**
     * The river noise behind its zooms. The original never gave these zooms the world's seed (only the noise itself has it, through the river map), so
     * the mutated variants keep their shapes from world to world; seeding them here moves every one of them.
     */
    private final GenLayer riverLayer;

    public GenLayerHills(long seed, GenLayer biomes, GenLayer rivers) {
        super(seed);
        this.parent = biomes;
        this.riverLayer = rivers;
    }

    /** The mutated variant of each biome id, -1 without one; the biomes are registered long before a world makes its layers. */
    private volatile int[] mutations;

    private int mutation(int biome) {
        int[] known = mutations;
        if (known == null) {
            known = new int[256];
            for (int i = 0; i < known.length; i++) {
                Biome mutated = Biome.getMutationForBiome(Biome.getBiome(i));
                known[i] = mutated == null ? -1 : id(mutated);
            }
            mutations = known;
        }
        return biome >= 0 && biome < known.length ? known[biome] : -1;
    }

    private static int hills(int b) {
        if (b == id(Biomes.DESERT)) return id(Biomes.DESERT_HILLS);
        if (b == id(Biomes.FOREST)) return id(Biomes.FOREST_HILLS);
        if (b == id(Biomes.BIRCH_FOREST)) return id(Biomes.BIRCH_FOREST_HILLS);
        if (b == id(Biomes.ROOFED_FOREST)) return id(Biomes.PLAINS);
        if (b == id(Biomes.TAIGA)) return id(Biomes.TAIGA_HILLS);
        if (b == id(Biomes.REDWOOD_TAIGA)) return id(Biomes.REDWOOD_TAIGA_HILLS);
        if (b == id(Biomes.COLD_TAIGA)) return id(Biomes.COLD_TAIGA_HILLS);
        if (b == id(Biomes.ICE_PLAINS)) return id(Biomes.ICE_MOUNTAINS);
        if (b == id(Biomes.JUNGLE)) return id(Biomes.JUNGLE_HILLS);
        if (b == id(Biomes.OCEAN)) return id(Biomes.DEEP_OCEAN);
        if (b == id(Biomes.EXTREME_HILLS)) return id(Biomes.EXTREME_HILLS_WITH_TREES);
        if (b == id(Biomes.SAVANNA)) return id(Biomes.SAVANNA_PLATEAU);
        if (biomesEqualOrMesaPlateau(b, id(Biomes.MESA_ROCK))) return id(Biomes.MESA);
        return b;
    }

    @Override
    public int[] getInts(int x, int z, int w, int h) {
        int pw = w + 2;
        int[] in = parent.getInts(x - 1, z - 1, pw, h + 2);
        int[] river = riverLayer.getInts(x - 1, z - 1, pw, h + 2);
        int[] out = IntCache.getIntCache(w * h);
        for (int i = 0; i < h; i++) {
            for (int j = 0; j < w; j++) {
                initChunkSeed(j + x, i + z);
                int c = in[j + 1 + (i + 1) * pw];
                int r = river[j + 1 + (i + 1) * pw];
                boolean noise = (r - 2) % 29 == 0;
                Biome biome = Biome.getBiome(c);
                if (c != 0 && r >= 2 && (r - 2) % 29 == 1 && !(biome != null && biome.isMutation())) {
                    int mutated = mutation(c);
                    out[j + i * w] = mutated < 0 ? c : mutated;
                } else if (nextInt(3) != 0 && !noise) {
                    out[j + i * w] = c;
                } else {
                    int hill = c == id(Biomes.PLAINS) ? (nextInt(3) == 0 ? id(Biomes.FOREST_HILLS) : id(Biomes.FOREST))
                            : c == id(Biomes.DEEP_OCEAN) && nextInt(3) == 0 ? (nextInt(2) == 0 ? id(Biomes.PLAINS) : id(Biomes.FOREST))
                            : hills(c);
                    if (noise && hill != c) {
                        hill = mutation(hill);
                        if (hill < 0) hill = c;
                    }
                    int same = 0;
                    if (hill != c) {
                        if (biomesEqualOrMesaPlateau(in[j + 1 + i * pw], c)) same++;
                        if (biomesEqualOrMesaPlateau(in[j + 2 + (i + 1) * pw], c)) same++;
                        if (biomesEqualOrMesaPlateau(in[j + (i + 1) * pw], c)) same++;
                        if (biomesEqualOrMesaPlateau(in[j + 1 + (i + 2) * pw], c)) same++;
                    }
                    out[j + i * w] = same >= 3 ? hill : c;
                }
            }
        }
        return out;
    }
}
