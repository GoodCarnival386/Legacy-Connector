package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.layer.GenLayer;
import legacyconnector.v1_7_10.net.minecraft.world.gen.layer.GenLayerShore;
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

    /** The shore layer read in 1.7.10: jungles keep an edge, mesas a desert around them, and a library mod's hook names the shore. */
    @Test
    void shoresAreTheOriginals() {
        int ocean = BiomeGenBase.ocean.biomeID, plains = BiomeGenBase.plains.biomeID;
        assertEquals(BiomeGenBase.beach.biomeID, GenLayerShore.mcc$at(plains));
        assertEquals(BiomeGenBase.stoneBeach.biomeID, GenLayerShore.mcc$at(BiomeGenBase.extremeHills.biomeID));
        assertEquals(BiomeGenBase.coldBeach.biomeID, GenLayerShore.mcc$at(BiomeGenBase.icePlains.biomeID));
        assertEquals(BiomeGenBase.mesa.biomeID, GenLayerShore.mcc$at(BiomeGenBase.mesa.biomeID));
        assertEquals(BiomeGenBase.jungleEdge.biomeID, between(BiomeGenBase.jungle.biomeID, plains));
        assertEquals(BiomeGenBase.jungle.biomeID, between(BiomeGenBase.jungle.biomeID, BiomeGenBase.forest.biomeID));
        assertEquals(BiomeGenBase.desert.biomeID, between(BiomeGenBase.mesa.biomeID, plains));
        assertEquals(plains, between(plains, BiomeGenBase.forest.biomeID));
        var before = GenLayerShore.mcc$shoreHook;
        try {
            GenLayerShore.mcc$shoreHook = (biome, planned) -> biome == plains ? 77 : planned;
            assertEquals(77, GenLayerShore.mcc$at(plains));
            assertEquals(ocean, GenLayerShore.mcc$at(ocean));
            assertEquals(BiomeGenBase.beach.biomeID, GenLayerShore.mcc$at(BiomeGenBase.forest.biomeID));
        } finally {
            GenLayerShore.mcc$shoreHook = before;
        }
    }

    private static int dry, streams;

    /** A river layer's hook: no river through one biome, a mod's own one through the next, the game's elsewhere. */
    public static void rivers(int[] biomes, int[] rivers, int[] out, int i) {
        out[i] = biomes[i] == dry ? dry : biomes[i] == streams ? dry : rivers[i];
    }

    /** Where the hook lets no river in, the biome itself lies over the modern river; where it names a biome, that one; elsewhere the river stays. */
    @Test
    void aBiomeThatKeepsRiversOutCoversThem() throws Exception {
        BiomeGenBase[] made = new BiomeGenBase[3];
        var before = BiomeGenBase.getBiomeGenArray().clone();
        for (int i = 0; i < 3; i++) {
            made[i] = new BiomeGenBase(180 + i, true) {};
            made[i].setBiomeName("River Test " + i);
            made[i].mcc$owner = "rivertest";
        }
        dry = made[0].biomeID;
        streams = made[1].biomeID;
        var site = BiomeAmounts1710.hook(CoremodSitesGen.RIVER_MIX, OldBiomeMap1710Test.class.getMethod("rivers", int[].class, int[].class, int[].class, int.class), "([I[I[II)V");
        try {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, made[0].mcc$modernId());
            assertEquals(key, OldBiomeMap1710.river(made[0]));
            assertEquals(key, OldBiomeMap1710.river(made[1]));
            org.junit.jupiter.api.Assertions.assertNull(OldBiomeMap1710.river(made[2]));
        } finally {
            site.close();
            System.arraycopy(before, 0, BiomeGenBase.getBiomeGenArray(), 0, before.length);
        }
    }

    /** One cell of the biome with the other on all sides. */
    private static int between(int biome, int around) {
        return new GenLayerShore(1000L, new GenLayer(1L) {
            @Override
            public int[] getInts(int x, int z, int w, int h) {
                int[] out = new int[w * h];
                java.util.Arrays.fill(out, around);
                out[w * h / 2] = biome;
                return out;
            }
        }).getInts(0, 0, 1, 1)[0];
    }
}
