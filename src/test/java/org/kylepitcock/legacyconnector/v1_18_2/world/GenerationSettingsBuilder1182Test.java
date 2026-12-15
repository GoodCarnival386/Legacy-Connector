package org.kylepitcock.legacyconnector.v1_18_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.world.BiomeGenerationSettingsBuilder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_17_1.world.Features1171;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Worldgen1192;

/** Forge 1.16-1.18's generation builder, a game {@code Builder} on NeoForge: what a mod adds through it lands in the modifier's builder. */
class GenerationSettingsBuilder1182Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void additionsThroughTheGameBuilderReachTheModifiersBuilder() {
        BiomeGenerationSettingsBuilder modifier = new BiomeGenerationSettingsBuilder(new BiomeGenerationSettings.PlainBuilder().build());
        BiomeGenerationSettings.Builder forge = new GenerationSettingsBuilder1182(modifier);
        ConfiguredFeature<?, ?> ore = new ConfiguredFeature<>(Feature.ORE, new OreConfiguration(Worldgen1192.naturalStone(), Blocks.STONE.defaultBlockState(), 2));
        // a 1.16 mod's own method typed with the game builder: generation.addFeature(step, configuredFeature) (the mc-calls.tsv row)
        assertSame(forge, Features1171.addFeature(forge, GenerationStep.Decoration.UNDERGROUND_ORES, ore));
        // a 1.18 mod's holder, chained on what addFeature answered
        Holder<PlacedFeature> placed = Features1171.placed(ore);
        Worldgen1192.addFeature(Worldgen1192.addFeature(forge, GenerationStep.Decoration.VEGETAL_DECORATION, placed), GenerationStep.Decoration.VEGETAL_DECORATION, placed);
        assertEquals(1, modifier.getFeatures(GenerationStep.Decoration.UNDERGROUND_ORES).size());
        assertEquals(2, modifier.getFeatures(GenerationStep.Decoration.VEGETAL_DECORATION).size());
        // Forge's live lists are the modifier's
        assertSame(modifier.getFeatures(GenerationStep.Decoration.UNDERGROUND_ORES), ((GenerationSettingsBuilder1182) forge).getFeatures(GenerationStep.Decoration.UNDERGROUND_ORES));
        assertEquals(1, forge.build().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).size());
        assertSame(modifier, GenerationSettingsBuilder1182.unwrap(forge));
    }
}
