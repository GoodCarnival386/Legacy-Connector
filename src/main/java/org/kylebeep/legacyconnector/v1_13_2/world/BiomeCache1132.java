package org.kylebeep.legacyconnector.v1_13_2.world;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import java.util.concurrent.TimeUnit;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Misc1144;

/** 1.13's {@code BiomeCache}: the biomes of a chunk's 16x16 columns, kept for 30 seconds after they were last asked for. Members keep their 1.13 ids. */
public class BiomeCache1132 {
    private final BiomeSource source;
    private final LoadingCache<ChunkPos, Entry> chunks = CacheBuilder.newBuilder().expireAfterAccess(30000L, TimeUnit.MILLISECONDS)
            .build(new CacheLoader<>() {
                @Override
                public Entry load(ChunkPos pos) {
                    return new Entry(pos.x, pos.z);
                }
            });

    public BiomeCache1132(BiomeSource source) {
        this.source = source;
    }

    /** {@code getEntry(blockX, blockZ)}. */
    public Entry func_76840_a(int x, int z) {
        return chunks.getUnchecked(new ChunkPos(x >> 4, z >> 4));
    }

    /** {@code getBiome(blockX, blockZ, otherwise)}. */
    public Biome func_180284_a(int x, int z, Biome otherwise) {
        Biome biome = func_76840_a(x, z).func_76885_a(x, z);
        return biome == null ? otherwise : biome;
    }

    /** {@code cleanupCache()}: nothing in 1.13 either. */
    public void func_76838_a() {}

    /** {@code getCachedBiomes(blockX, blockZ)}, row by row. */
    public Biome[] func_76839_e(int x, int z) {
        return func_76840_a(x, z).biomes;
    }

    public class Entry {
        private final Biome[] biomes;

        public Entry(int chunkX, int chunkZ) {
            this.biomes = Misc1144.getBiomeBlock(source, chunkX << 4, chunkZ << 4, 16, 16, false);
        }

        /** {@code getBiome(blockX, blockZ)}. */
        public Biome func_76885_a(int x, int z) {
            return biomes[x & 15 | (z & 15) << 4];
        }
    }
}
