package org.kylebeep.legacyconnector.v1_16_5.newbiome;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BiomeManager1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BiomeManager1165.BiomeEntry;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BiomeManager1165.BiomeType;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.Layers;
import org.kylebeep.legacyconnector.v1_16_5.world.BiomeTerrain1165;

/** 1.16's biome layers with a climate from outside. */
class OldBiomeMap1165Test {
    private static final int DESERT = 2, SNOWY_TUNDRA = 12, FOREST = 4, PLAINS = 1;
    private static final ResourceKey<Biome> GROVE = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("mapmod", "grove"));
    private static final ResourceKey<Biome> FEN = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("mapmod", "fen"));
    private final BiomeEntry grove = new BiomeEntry(GROVE, 60), fen = new BiomeEntry(FEN, 10);

    @BeforeAll
    static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        BiomeTerrain1165.setTerrain(GROVE.location().toString(), 0.45F, 0.3F);
        BiomeTerrain1165.setTerrain(FEN.location().toString(), -0.2F, 0.1F);
    }

    @BeforeEach
    void list() {
        BiomeManager1165.addBiome(BiomeType.WARM, grove);
        BiomeManager1165.addBiome(BiomeType.WARM, fen);
    }

    @AfterEach
    void unlist() {
        BiomeManager1165.removeBiome(BiomeType.WARM, grove);
        BiomeManager1165.removeBiome(BiomeType.WARM, fen);
    }

    private static Map<Integer, Integer> count(OldBiomeMap.Cells climates, int fromX, int tiles) {
        OldBiomeMap.Layers map = new OldBiomeMap1165().open(5, climates);
        Map<Integer, Integer> out = new TreeMap<>();
        for (int i = 0; i < tiles; i++) for (int j = 0; j < tiles; j++) {
            for (int id : map.read(fromX + i * 640, j * 640, 16, 16)) out.merge(id, 1, Integer::sum);
        }
        return out;
    }

    @Test
    void aCellIsAKilometre() {
        assertEquals(256, new OldBiomeMap1165().cell(), "numbers of 4 blocks at the default biome size");
        // the border of two climates lies where the cells' border is, to within what the zooms move it
        OldBiomeMap.Cells halves = (x, z) -> x < 0 ? OldBiomeMap.ICY : OldBiomeMap.HOT;
        assertTrue(count(halves, 640, 6).keySet().containsAll(Set.of(DESERT)) && !count(halves, 640, 6).containsKey(SNOWY_TUNDRA));
        assertTrue(count(halves, -640 * 7, 6).containsKey(SNOWY_TUNDRA) && !count(halves, -640 * 7, 6).containsKey(DESERT));
    }

    @Test
    void landWithoutRiversAndOnlyTheBiomesOfTheClimate() {
        for (int climate = OldBiomeMap.HOT; climate <= OldBiomeMap.ICY; climate++) {
            int c = climate;
            Set<Integer> ids = new TreeSet<>(count((x, z) -> c, 0, 12).keySet());
            assertTrue(ids.stream().noneMatch(id -> Layers.isOcean(id) || id == 7 || id == 11 || id < 0), climate + " " + ids);
            assertEquals(climate == OldBiomeMap.WARM, ids.contains(LegacyBiomeIds1165.id(GROVE.location())), climate + " " + ids);
        }
    }

    /** 60 of 130 on the warm list; one area in 13 goes to the special biomes, jungles here. */
    @Test
    void aBiomeHasTheShareOfItsWeight() {
        Map<Integer, Integer> ids = count((x, z) -> OldBiomeMap.WARM, 0, 40);
        double all = ids.values().stream().mapToInt(Integer::intValue).sum();
        double share = ids.get(LegacyBiomeIds1165.id(GROVE.location())) / all;
        assertEquals(60 / 130.0 * 12 / 13, share, 0.05, ids.toString());
        assertTrue(ids.containsKey(FOREST) && ids.containsKey(PLAINS), ids.toString());
    }

    @Test
    void theSameSeedGivesTheSameMapWhateverIsReadFirst() {
        OldBiomeMap.Layers one = new OldBiomeMap1165().open(9, (x, z) -> OldBiomeMap.WARM), two = new OldBiomeMap1165().open(9, (x, z) -> OldBiomeMap.WARM);
        two.read(5000, 5000, 32, 32);
        assertArrayEquals(one.read(100, -300, 32, 32), two.read(100, -300, 32, 32));
    }

    @Test
    void theListsHaveTheGamesWeightsAndTheMods() {
        var warm = new OldBiomeMap1165().lists().get(OldBiomeMap.WARM - 1);
        assertEquals(OldBiomeMap.WARM, warm.climate());
        assertEquals(60, warm.game());
        assertEquals(10, warm.swamp());
        assertEquals(Map.of(LegacyBiomeIds1165.id(GROVE.location()), 60, LegacyBiomeIds1165.id(FEN.location()), 10), warm.mods());
    }

    @Test
    void theBiomesBringTheirGround() {
        var made = OldBiomeMap1165.drawn(b -> true);
        var g = made.stream().filter(d -> d.biome().equals(GROVE)).findFirst().orElseThrow();
        var f = made.stream().filter(d -> d.biome().equals(FEN)).findFirst().orElseThrow();
        assertEquals(OldBiomeMap.Relief.ROLLING, g.relief());
        assertEquals(OldBiomeMap.Relief.LOW, f.relief());
        assertEquals(0.45F, g.height());
        assertEquals(0.3F, g.variation());
        assertEquals(null, g.river());
        assertEquals(null, g.shore());
        assertTrue(OldBiomeMap1165.drawn(b -> !b.equals(FEN)).stream().noneMatch(d -> d.biome().equals(FEN)), "not in this world");
    }

    /** The placement by look-alike climates leaves these biomes to the map. */
    @Test
    void theBiomesArePlacedOnlyOnce() {
        assertEquals(Set.of(GROVE, FEN), Set.copyOf(new OldBiomeMap1165().biomes().stream().map(OldBiomeMap.Drawn::biome).toList()));
    }
}
