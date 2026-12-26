package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A superflat world without decoration keeps the legacy generators of its biome, in their step and order, and nothing else of it. */
class FlatWorldGeneratorsTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Holder<PlacedFeature> placed(Feature<NoneFeatureConfiguration> feature) {
        return Holder.direct(new PlacedFeature(Holder.direct(new ConfiguredFeature<>(feature, NoneFeatureConfiguration.INSTANCE)), List.of()));
    }

    @Test
    void onlyTheLegacyFeaturesComeBack() {
        FlatLevelGeneratorSettings settings = null;
        var legacy = placed(new LegacyWorldGenFeature(NoneFeatureConfiguration.CODEC));
        var vanilla = placed(Feature.DESERT_WELL);
        List<HolderSet<PlacedFeature>> biome = List.of(HolderSet.direct(vanilla), HolderSet.direct(vanilla, legacy));
        var builder = new BiomeGenerationSettings.PlainBuilder();
        var made = builder.build();
        var full = FlatWorldGenerators.complete(settings, biome, made, builder::addFeature, builder::build);
        assertEquals(2, full.features().size());
        assertEquals(0, full.features().get(0).size());
        assertEquals(List.of(legacy), full.features().get(1).stream().toList());
        // a decorated one has them already
        assertSame(full, FlatWorldGenerators.complete(settings, biome, full, builder::addFeature, builder::build));
        assertSame(made, FlatWorldGenerators.complete(settings, List.of(HolderSet.direct(vanilla)), made, builder::addFeature, builder::build));
    }
}
