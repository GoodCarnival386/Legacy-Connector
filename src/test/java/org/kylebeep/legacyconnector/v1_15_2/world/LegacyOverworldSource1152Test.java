package org.kylebeep.legacyconnector.v1_15_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152;

/** The game decorates only the biomes a source names: a mod's overworld source names those it answers, which its super class does not know. */
class LegacyOverworldSource1152Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Biome biome(String name) {
        return Biomes1152.registry().get(ResourceLocation.withDefaultNamespace(name));
    }

    /** As Biomes O' Plenty writes it: reads its super class's list in the constructor, before its own layers are there. */
    static final class ModSource extends LegacyOverworldSource1152 {
        final Set<Biome> read;
        private final Biome east, west;

        ModSource() {
            super(new LegacyOverworldSourceSettings1152(null));
            read = Generation1152.possibleBiomes(this);
            east = biome("end_barrens");
            west = biome("warped_forest");
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            if (east == null) throw new IllegalStateException("asked before the layers are there");
            return Holder.direct(x >= 0 ? east : west);
        }
    }

    private static Set<Biome> values(Set<Holder<Biome>> holders) {
        return holders.stream().map(Holder::value).collect(Collectors.toSet());
    }

    @Test
    void aModsSourceNamesTheBiomesItAnswers() {
        ModSource source = new ModSource();
        assertTrue(source.read.contains(biome("plains")));
        assertFalse(source.read.contains(biome("end_barrens")), "the super class's own list");
        Set<Biome> named = values(source.possibleBiomes());
        assertTrue(named.contains(biome("end_barrens")) && named.contains(biome("warped_forest")), "those it answers");
        assertTrue(named.containsAll(source.read), "and those it was given");
        assertTrue(named.contains(biome("mushroom_fields")) && named.contains(biome("deep_dark")), "and every other one: a rare biome cannot be asked for");
        assertEquals(source.possibleBiomes().size(), named.size(), "each once");
    }

    /** The answer of a biome far from the origin, in one cell only, which no search for biomes would meet. */
    @Test
    void aBiomeInASingleFarCellIsNamed() {
        Biome rare = biome("ice_spikes");
        LegacyBiomeSource1152 source = new LegacyBiomeSource1152() {
            @Override
            public Biome getNoiseBiome(int x, int z) {
                return x == 1_000_003 && z == -999_983 ? rare : biome("plains");
            }
        };
        assertSame(rare, source.getNoiseBiome(1_000_003, 16, -999_983));
        assertTrue(values(source.possibleBiomes()).contains(rare));
    }

    @Test
    void theGameCanOrderTheFeaturesOfAllThatIsNamed() {
        Set<Holder<Biome>> named = new ModSource().possibleBiomes();
        assertEquals(values(named), Biomes1152.registry().stream().collect(Collectors.toSet()), "none left out");
        FeatureSorter.buildFeaturesPerStep(List.copyOf(named), h -> h.value().getGenerationSettings().features(), true);
    }

    @Test
    void aBiomeThatContradictsTheNamedOnesIsLeftOut() {
        Holder<PlacedFeature> a = feature(), b = feature();
        Holder<Biome> named = with(a, b), last = with(b), against = with(b, a);
        assertEquals(List.of(named, last), List.copyOf(LegacyBiomeSource1152.together(List.of(named), List.of(against, last))));
        assertEquals(List.of(against, last), List.copyOf(LegacyBiomeSource1152.together(List.of(against), List.of(named, last))), "the named ones come first");
    }

    private static Holder<PlacedFeature> feature() {
        return Holder.direct(new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.NO_OP, new NoneFeatureConfiguration())), new java.util.ArrayList<>(List.of(CountPlacement.of(++made)))));
    }

    private static int made;

    @SafeVarargs
    private static Holder<Biome> with(Holder<PlacedFeature>... features) {
        BiomeGenerationSettings.PlainBuilder settings = new BiomeGenerationSettings.PlainBuilder();
        for (Holder<PlacedFeature> f : features) settings.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, f);
        return Holder.direct(new Biome.BiomeBuilder().hasPrecipitation(false).temperature(0.5F).downfall(0.5F)
                .specialEffects(new BiomeSpecialEffects.Builder().fogColor(1).waterColor(1).waterFogColor(1).skyColor(1).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY).generationSettings(settings.build()).build());
    }

    @Test
    void theGamesSourceKeepsItsList() {
        Set<Biome> named = values(new LegacyOverworldSource1152(new LegacyOverworldSourceSettings1152(null)).possibleBiomes());
        assertTrue(named.contains(biome("plains")));
        assertFalse(named.contains(biome("end_barrens")));
    }
}
