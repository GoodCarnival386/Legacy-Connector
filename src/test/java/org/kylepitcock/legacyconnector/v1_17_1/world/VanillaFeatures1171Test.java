package org.kylepitcock.legacyconnector.v1_17_1.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The game features 1.16 mods read from {@code Features}: every one places something, with the placement 1.16's carried. */
class VanillaFeatures1171Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void everyRowOfTheTableIsAFeatureThatPlaces() throws Exception {
        List<String> nothing = new ArrayList<>();
        int rows = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.17.1/mc-fields.tsv"))) {
            String[] f = l.split("\t");
            if (!f[0].equals("net/minecraft/data/worldgen/Features") || !f[2].endsWith("/ConfiguredFeature;")) continue;
            rows++;
            ConfiguredFeature<?, ?> feature = VanillaFeatures1171.field(f[1]);
            if (feature.feature() == Feature.NO_OP) nothing.add(f[1]);
        }
        assertTrue(rows > 150, "rows " + rows);
        assertEquals(List.of(), nothing);
    }

    @Test
    void aDecoratedOneCarriesItsPlacementAndABareOneDoesNot() {
        ConfiguredFeature<?, ?> grass = VanillaFeatures1171.field("PATCH_GRASS_NORMAL");
        assertSame(DecoratedFeature1171.INSTANCE, grass.feature());
        var config = (DecoratedFeature1171.Config) grass.config();
        assertSame(Feature.RANDOM_PATCH, config.feature().value().feature());
        assertTrue(!config.placement().isEmpty() && config.placement().stream().noneMatch(m -> m instanceof BiomeFilter));
        // the biome's list checks its biome, once
        assertEquals(1, Features1171.placed(grass).value().placement().stream().filter(m -> m instanceof BiomeFilter).count());
        assertNotSame(DecoratedFeature1171.INSTANCE, VanillaFeatures1171.field("OAK").feature());
        var twice = (DecoratedFeature1171.Config) VanillaFeatures1171.field("SPRING_LAVA_DOUBLE").config();
        assertEquals(2, twice.placement().stream().filter(m -> m instanceof CountPlacement).count());
    }
}
