package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A mod replaces the biome cache's containers by reflection: the fields carry the old names and types that take what the mod puts in. */
class BiomeCacheFieldsTest {
    @Test
    void oneTwelve() throws Exception {
        Class<?> cache = legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeCache.class;
        assertTrue(cache.getDeclaredField("cacheMap").getType().isAssignableFrom(it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap.class));
        assertTrue(java.util.List.class.isAssignableFrom(cache.getDeclaredField("cache").getType()));
    }

    @Test
    void oneSeven() throws Exception {
        Class<?> cache = legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeCache.class;
        cache.getDeclaredField("cacheMap");
        assertTrue(java.util.List.class.isAssignableFrom(cache.getDeclaredField("cache").getType()));
    }
}
