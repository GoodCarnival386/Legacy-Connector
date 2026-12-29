package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLayeredBiomeSource;
import org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyChunkGenerator;

/** The world type of an old world by its generator alone, as Re-Create sees it: a 1.7.10 mod's own terrain, its biome layers, and the game's. */
class GeneratorOptionsTypeName1710Test {
    private static HolderLookup.Provider game;

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        game = net.minecraft.data.registries.VanillaRegistries.createLookup();
    }

    @Test
    void ownTerrain() {
        var biomes = new FixedBiomeSource(game.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
        assertEquals("Hills", GeneratorOptions1122.typeName(new LegacyChunkGenerator(0, biomes, "Hills")));
        assertEquals("default", GeneratorOptions1122.typeName(new LegacyChunkGenerator(0, biomes)));
    }

    @Test
    void ownBiomeLayers() {
        var noise = game.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var list = game.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD);
        var layered = new LegacyLayeredBiomeSource(list, "MANYBIOMES", game.lookupOrThrow(Registries.BIOME));
        assertEquals("MANYBIOMES", GeneratorOptions1122.typeName(new NoiseBasedChunkGenerator(layered, noise)));
    }
}
