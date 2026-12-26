package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;

/** 1.7.10's biome layers with a climate from outside. */
class OldBiomeMap1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        PopulationEvents1710Test.bootstrap();
    }

    private static Set<Integer> ids(OldBiomeMap.Layers map, int x, int z) {
        Set<Integer> out = new TreeSet<>();
        for (int i = 0; i < 24; i++) {
            int[] tile = map.read(x + i * 700, z, 32, 32);
            for (int j = 0; j < 1024; j++) out.add(tile[j]);
        }
        return out;
    }

    @Test
    void aCellIsAKilometre() {
        assertEquals(256, new OldBiomeMap1710().cell(), "numbers of 4 blocks at the default biome size");
    }

    @Test
    void landOnlyAndOnlyTheBiomesOfTheClimate() {
        Set<Integer> icy = ids(new OldBiomeMap1710().open(5, (x, z) -> OldBiomeMap.ICY), 0, 0);
        Set<Integer> hot = ids(new OldBiomeMap1710().open(5, (x, z) -> OldBiomeMap.HOT), 0, 0);
        assertTrue(icy.contains(BiomeGenBase.icePlains.biomeID), icy.toString());
        assertTrue(hot.contains(BiomeGenBase.desert.biomeID), hot.toString());
        for (Set<Integer> ids : java.util.List.of(icy, hot)) {
            assertTrue(!ids.contains(BiomeGenBase.ocean.biomeID) && !ids.contains(BiomeGenBase.river.biomeID) && !ids.contains(-1), ids.toString());
        }
        assertTrue(!icy.contains(BiomeGenBase.desert.biomeID) && !hot.contains(BiomeGenBase.icePlains.biomeID), icy + " " + hot);
    }

    @Test
    void theClimateOfACellIsWhereTheCellIs() {
        OldBiomeMap.Layers map = new OldBiomeMap1710().open(5, (x, z) -> x < 0 ? OldBiomeMap.ICY : OldBiomeMap.HOT);
        assertTrue(ids(map, 1024, 0).contains(BiomeGenBase.desert.biomeID));
        assertTrue(!ids(map, 1024, 0).contains(BiomeGenBase.icePlains.biomeID));
        assertTrue(ids(map, -1024 - 24 * 700, 0).contains(BiomeGenBase.icePlains.biomeID));
        assertTrue(!ids(map, -1024 - 24 * 700, 0).contains(BiomeGenBase.desert.biomeID));
    }

    @Test
    void theSameSeedGivesTheSameMap() {
        int[] one = new OldBiomeMap1710().open(9, (x, z) -> OldBiomeMap.WARM).read(100, -300, 32, 32).clone();
        int[] two = new OldBiomeMap1710().open(9, (x, z) -> OldBiomeMap.WARM).read(100, -300, 32, 32).clone();
        assertEquals(java.util.Arrays.hashCode(java.util.Arrays.copyOf(one, 1024)), java.util.Arrays.hashCode(java.util.Arrays.copyOf(two, 1024)));
    }
}
