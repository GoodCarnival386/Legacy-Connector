package org.kylebeep.legacyconnector.v1_18_1.migrate;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.List;

/**
 * Placed features as 1.18 and 1.18.1 made them: from the configured feature itself, which 1.18.2 replaced by its registry holder. The holders are
 * direct ones; biome features are not sent to clients, and a placed feature the mod registers gets its own holder from the registry.
 */
public final class Placed1181 {
    private Placed1181() {}

    public static PlacedFeature placed(ConfiguredFeature<?, ?> feature, PlacementModifier[] placement) {
        return placed(feature, List.of(placement));
    }

    public static PlacedFeature placed(ConfiguredFeature<?, ?> feature, List<PlacementModifier> placement) {
        return new PlacedFeature(Holder.direct(feature), List.copyOf(placement));
    }

    public static BiomeGenerationSettings.Builder addFeature(BiomeGenerationSettings.PlainBuilder builder, GenerationStep.Decoration step, PlacedFeature feature) {
        // Worldgen1192: the direct holders get ids when the biome is built, and the mod chains on a Builder
        return org.kylebeep.legacyconnector.v1_19_2.migrate.Worldgen1192.addFeature(builder, step, Holder.direct(feature));
    }
}
