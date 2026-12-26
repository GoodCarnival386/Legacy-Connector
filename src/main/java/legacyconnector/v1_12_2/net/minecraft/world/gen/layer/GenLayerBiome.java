package legacyconnector.v1_12_2.net.minecraft.world.gen.layer;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeManager;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeManager.BiomeEntry;
import legacyconnector.v1_12_2.net.minecraftforge.common.BiomeManager.BiomeType;

/**
 * Turns climate codes into biomes: weighted picks from Forge's live lists ({@code BiomeManager}, with what mods added and took out) and the layer's own
 * desert entries behind them; special codes become mesa plateaus, jungles and mega taigas as in 1.12.
 */
public class GenLayerBiome extends GenLayer {
    private final List<BiomeEntry>[] biomes;
    private final legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorSettings settings;

    @SuppressWarnings("unchecked")
    public GenLayerBiome(long seed, GenLayer parent, legacyconnector.v1_12_2.net.minecraft.world.WorldType worldType,
            legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorSettings settings) {
        super(seed);
        this.parent = parent;
        this.biomes = new List[BiomeType.values().length];
        for (BiomeType type : BiomeType.values()) biomes[type.ordinal()] = new ArrayList<>(BiomeManager.getBiomes(type));
        List<BiomeEntry> desert = biomes[BiomeType.DESERT.ordinal()];
        if (worldType == legacyconnector.v1_12_2.net.minecraft.world.WorldType.DEFAULT_1_1) {
            desert.clear();
            for (var b : new legacyconnector.v1_12_2.net.minecraft.world.biome.Biome[] {Biomes.DESERT, Biomes.FOREST, Biomes.EXTREME_HILLS, Biomes.SWAMPLAND,
                    Biomes.PLAINS, Biomes.TAIGA}) desert.add(new BiomeEntry(b, 10));
            this.settings = null;
        } else {
            desert.add(new BiomeEntry(Biomes.DESERT, 30));
            desert.add(new BiomeEntry(Biomes.SAVANNA, 20));
            desert.add(new BiomeEntry(Biomes.PLAINS, 10));
            this.settings = settings;
        }
    }

    @Override
    public int[] getInts(int x, int z, int w, int h) {
        int[] in = parent.getInts(x, z, w, h);
        int[] out = IntCache.getIntCache(w * h);
        int fixed = settings == null ? -1 : settings.fixedBiome;
        for (int i = 0; i < h; i++) {
            for (int j = 0; j < w; j++) {
                initChunkSeed(j + x, i + z);
                int k = in[j + i * w];
                int special = (k & 3840) >> 8;
                k &= -3841;
                int idx = j + i * w;
                if (fixed >= 0) out[idx] = fixed;
                else if (k == 0 || isBiomeOceanic(k)) out[idx] = k == 0 ? id(Biomes.OCEAN) : k;
                else if (k == id(Biomes.MUSHROOM_ISLAND)) out[idx] = k;
                else if (k == 1) out[idx] = special > 0 ? (nextInt(3) == 0 ? id(Biomes.MESA_CLEAR_ROCK) : id(Biomes.MESA_ROCK)) : pick(BiomeType.DESERT);
                else if (k == 2) out[idx] = special > 0 ? id(Biomes.JUNGLE) : pick(BiomeType.WARM);
                else if (k == 3) out[idx] = special > 0 ? id(Biomes.REDWOOD_TAIGA) : pick(BiomeType.COOL);
                else if (k == 4) out[idx] = pick(BiomeType.ICY);
                else out[idx] = id(Biomes.MUSHROOM_ISLAND);
            }
        }
        return out;
    }

    private int pick(BiomeType type) {
        List<BiomeEntry> list = biomes[type.ordinal()];
        int total = 0;
        for (BiomeEntry e : list) total += e.itemWeight;
        if (total <= 0) return id(Biomes.PLAINS);
        // the game's own list in steps of ten: the same numbers as before Forge's lists, so a seed kept its biomes
        int n = BiomeManager.isTypeListModded(type) || total < 10 ? nextInt(total) : nextInt(total / 10) * 10;
        for (BiomeEntry e : list) {
            n -= e.itemWeight;
            if (n < 0) return id(e.biome);
        }
        return id(Biomes.PLAINS);
    }
}
