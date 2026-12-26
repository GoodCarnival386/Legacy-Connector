package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap.Drawn;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap.Kind;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap.Relief;

/** Where a mod's biome of the old biome map may stand in the modern overworld. */
class OldBiomeMapTest {
    private static final ResourceKey<Biome> HILLS = key("hills"), CITY = key("city"), MARSH = key("marsh"), PEAKS = key("peaks"), STREAM = key("stream");
    /** By id: a place's id is its x. */
    private static final OldBiomeMap.Source SOURCE = new OldBiomeMap.Source() {
        @Override
        public String version() {
            return "test";
        }

        @Override
        public int cell() {
            return 256;
        }

        @Override
        public List<Drawn> biomes() {
            return List.of(new Drawn(1, HILLS, Relief.ROLLING, STREAM), new Drawn(2, CITY, Relief.FLAT, null, STREAM), new Drawn(3, PEAKS, Relief.HIGH, null),
                    new Drawn(5, MARSH, Relief.LOW, null));
        }

        @Override
        public OldBiomeMap.Layers open(long seed, OldBiomeMap.Cells cells) {
            return (x, z, w, d) -> {
                int[] out = new int[w * d + 5]; // pooled arrays are longer than asked for
                for (int i = 0; i < w * d; i++) out[i] = x + i % w;
                return out;
            };
        }
    };

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("test", name));
    }

    private static Climate.TargetPoint climate(float temperature, float continentalness, float erosion) {
        return Climate.target(temperature, 0, continentalness, erosion, 0, 0);
    }

    private static final Climate.TargetPoint FLAT = climate(0, 0.2F, 0.3F), SLOPING = climate(0, 0.2F, -0.5F);

    private static ResourceKey<Biome> choose(Kind kind, Climate.TargetPoint climate, int x) {
        return OldBiomeMap.choose(List.of(new OldBiomeMap.Laid(SOURCE, 1, (cx, cz) -> OldBiomeMap.WARM)), kind, climate, x, 5);
    }

    @Test
    void theMapsBiomeStandsOnLand() {
        assertEquals(HILLS, choose(Kind.LAND, FLAT, 1));
        assertEquals(HILLS, choose(Kind.LAND, SLOPING, 1));
        assertNull(choose(Kind.LAND, FLAT, 4), "one of the game's own: the modern biome stays");
        assertNull(choose(Kind.STAYS, FLAT, 1), "water, shores, peaks and caves");
    }

    @Test
    void aShoreStaysUnlessTheModHasOneOfItsOwn() {
        assertEquals(STREAM, choose(Kind.SHORE, SLOPING, 2));
        assertNull(choose(Kind.SHORE, FLAT, 1));
    }

    @Test
    void aRiverStaysUnlessTheModHasOneOfItsOwn() {
        assertEquals(STREAM, choose(Kind.RIVER, FLAT, 1));
        assertNull(choose(Kind.RIVER, FLAT, 2));
    }

    @Test
    void theGroundFitsTheBiome() {
        assertEquals(CITY, choose(Kind.LAND, FLAT, 2));
        assertNull(choose(Kind.LAND, SLOPING, 2), "a flat biome is not cut into a hill (#339)");
        assertEquals(MARSH, choose(Kind.LAND, climate(0, 0, 0.3F), 5));
        assertNull(choose(Kind.LAND, climate(0, 0, 0.3F), 2), "a city needs dry land, a swamp may be near the coast");
        assertNull(choose(Kind.LAND, climate(0, -0.15F, 0.3F), 5), "the beach");
        assertNull(choose(Kind.LAND, SLOPING, 5));
        assertEquals(MARSH, choose(Kind.LAND, climate(0, 0.2F, -0.1F), 5), "low land that rises a little");
        assertNull(choose(Kind.LAND, climate(0, 0.2F, -0.1F), 2), "not flat enough for a city");
        assertNull(choose(Kind.LAND, climate(0, 0.5F, -0.1F), 5), "far inland that band has hills");
        assertEquals(PEAKS, choose(Kind.SLOPE, SLOPING, 3));
        assertNull(choose(Kind.SLOPE, SLOPING, 1));
    }

    @Test
    void theClimateMayDifferByOneStep() {
        assertEquals(HILLS, choose(Kind.LAND, climate(-0.3F, 0.2F, 0.3F), 1));
        assertEquals(HILLS, choose(Kind.LAND, climate(0.8F, 0.2F, 0.3F), 1));
        assertNull(choose(Kind.LAND, climate(-0.8F, 0.2F, 0.3F), 1), "warm land's biome in the snow");
    }

    @Test
    void theLandHasTheOldClimates() {
        assertEquals(OldBiomeMap.ICY, OldBiomeMap.climate(-4801));
        assertEquals(OldBiomeMap.COOL, OldBiomeMap.climate(-4800));
        assertEquals(OldBiomeMap.COOL, OldBiomeMap.climate(-501), "forest and plains were on the cool list");
        assertEquals(OldBiomeMap.WARM, OldBiomeMap.climate(-500));
        assertEquals(OldBiomeMap.WARM, OldBiomeMap.climate(3099));
        assertEquals(OldBiomeMap.HOT, OldBiomeMap.climate(3100));
    }

    @Test
    void onlyWhatTheMapDoesNotPlaceIsPlacedByClimate() {
        var land = new BiomePlacement.Entry(HILLS, Biomes.FOREST, 10);
        var ocean = new BiomePlacement.Entry(HILLS, Biomes.OCEAN, 1);
        var other = new BiomePlacement.Entry(key("other"), Biomes.FOREST, 10);
        OldBiomeMap.add(SOURCE);
        try {
            assertEquals(List.of(ocean, other), OldBiomeMap.uncovered(List.of(land, ocean, other)));
        } finally {
            OldBiomeMap.remove(SOURCE);
        }
    }

    @Test
    void aFailingMapLeavesTheModernBiomes() {
        var broken = new OldBiomeMap.Source() {
            @Override
            public String version() {
                return "broken";
            }

            @Override
            public int cell() {
                return 256;
            }

            @Override
            public List<Drawn> biomes() {
                return SOURCE.biomes();
            }

            @Override
            public OldBiomeMap.Layers open(long seed, OldBiomeMap.Cells cells) {
                return (x, z, w, d) -> {
                    throw new IllegalStateException("a mod's layer");
                };
            }
        };
        var map = new OldBiomeMap.Laid(broken, 1, (x, z) -> OldBiomeMap.WARM);
        assertNull(map.at(1, 5));
        assertNull(map.at(900, 5));
    }
}
