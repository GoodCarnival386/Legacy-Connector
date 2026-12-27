package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The top of the world names the biome of a column's surface; y 0, where old mods ask, often names a cave. */
class ColumnBiomeTest {
    private static final Set<ResourceKey<Biome>> CAVES = Set.of(Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES, Biomes.DEEP_DARK);

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theTopOfTheWorldNamesTheSurface() {
        HolderLookup.Provider game = VanillaRegistries.createLookup();
        var source = MultiNoiseBiomeSource.createFromPreset(game.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var settings = game.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
        Climate.Sampler climate = RandomState.create(settings.value(), game.lookupOrThrow(Registries.NOISE), 20261225L).sampler();
        int cavesAtZero = 0, forests = 0;
        for (int i = 0; i < 80; i++) {
            for (int j = 0; j < 80; j++) {
                int x = i * 64 - 2560, z = j * 64 - 2560;
                var top = source.getNoiseBiome(x, 319 >> 2, z, climate);
                var t = climate.sample(x, 0, z);
                var surface = source.getNoiseBiome(new Climate.TargetPoint(t.temperature(), t.humidity(), t.continentalness(), t.erosion(), 0, t.weirdness()));
                assertEquals(surface, top, x + "," + z);
                assertTrue(CAVES.stream().noneMatch(top::is), x + "," + z + " " + top);
                if (CAVES.stream().anyMatch(source.getNoiseBiome(x, 0, z, climate)::is)) {
                    cavesAtZero++;
                    if (top.is(Biomes.DARK_FOREST)) forests++;
                }
            }
        }
        assertTrue(cavesAtZero > 200 && forests > 0, cavesAtZero + " columns with a cave biome at y 0, " + forests + " of them dark forest");
        System.out.println("ColumnBiomeTest: of 6400 columns " + cavesAtZero + " have a cave biome at y 0, " + forests + " of them under a dark forest");
    }
}
