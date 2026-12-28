package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's stronghold search over 1.7.10's own layers: the same place and biome as before, from far fewer blocks worked out. */
class StrongholdSearch1710Test {
    /** 1.7.10's manager, counting the blocks its cache or a search asks it for. */
    private static final class Counting extends WorldChunkManager {
        final boolean areas;
        int calls;

        Counting(boolean areas) {
            super(20261228L, WorldType.DEFAULT);
            this.areas = areas;
        }

        @Override
        public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int w, int h, boolean cache) {
            calls++;
            if (!areas) throw new IllegalStateException("no areas");
            return super.getBiomeGenAt(out, x, z, w, h, cache);
        }
    }

    @Test
    void findsWhatTheColumnsFind() throws Exception {
        GameForTests.boot();
        var lookup = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME);
        HolderSet<Biome> biomes = HolderSet.direct(lookup.listElements().toList());
        var field = LegacyBiomeSource.class.getDeclaredField("manager");
        field.setAccessible(true);
        var now = new LegacyBiomeSource(0, biomes);
        var before = new LegacyBiomeSource(0, biomes);
        var manager = new Counting(true);
        field.set(now, manager);
        field.set(before, new Counting(false));
        java.util.function.Predicate<Holder<Biome>> wanted = h -> !h.is(Biomes.OCEAN) && !h.is(Biomes.DEEP_OCEAN) && !h.is(Biomes.RIVER);
        int found = 0;
        for (int i = 0; i < 24; i++) {
            int x = i * 1711 - 20000 | 8, z = 9000 - i * 977 | 8;
            var a = now.findBiomeHorizontal(x, 0, z, 112, wanted, RandomSource.create(i), null);
            var b = before.findBiomeHorizontal(x, 0, z, 112, wanted, RandomSource.create(i), null);
            assertEquals(b, a, "at " + x + " " + z);
            if (a != null) found++;
        }
        assertTrue(found > 5, found + " found");
        assertTrue(manager.calls >= 4, manager.calls + " areas asked for");
        assertNotNull(now.getNoiseBiome(0, 0, 0, null));
    }
}
