package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.StructureFeature1171;

/** A structure was a feature until 1.16: whatever type a mod's code holds it by, configuring it makes the same structure of a biome. */
class ConfiguredStructures1152Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aStructureHeldAsAFeatureStaysAStructure() {
        StructureFeature1171<?> structure = StructureFeature1171.PILLAGER_OUTPOST;
        Feature<?> asFeature = structure;
        var expected = Biomes1152.structureOf(Biomes1152.configuredStructure(structure, NoneFeatureConfiguration.INSTANCE));
        assertNotNull(expected);
        assertSame(structure, expected.feature);
        for (int biome = 0; biome < 2; biome++) {
            assertSame(expected, Biomes1152.structureOf(Features1171.configured(asFeature, NoneFeatureConfiguration.INSTANCE)), "one structure for all biomes");
        }
    }

    @Test
    void aPlainFeatureIsNoStructure() {
        assertNull(Biomes1152.structureOf(new ConfiguredFeature<>(Feature.VOID_START_PLATFORM, NoneFeatureConfiguration.INSTANCE)));
    }
}
