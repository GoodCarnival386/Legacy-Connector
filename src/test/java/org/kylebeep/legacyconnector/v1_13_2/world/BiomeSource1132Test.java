package org.kylebeep.legacyconnector.v1_13_2.world;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152;
import org.kylebeep.legacyconnector.v1_15_2.world.LegacyBiomeSource1152;

/** A 1.13 biome source as Biomes O' Plenty writes it: squares of cells, columns through the game's biome cache. */
class BiomeSource1132Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Biome biome(String name) {
        return Biomes1152.registry().get(ResourceLocation.withDefaultNamespace(name));
    }

    static final class Source extends LegacyBiomeSource1152 {
        private final BiomeCache1132 cache = new BiomeCache1132(this);
        final Biome cells = biome("desert"), even = biome("plains"), odd = biome("forest");

        @Override
        public Biome func_180300_a(BlockPos pos, Biome otherwise) {
            return cache.func_180284_a(pos.getX(), pos.getZ(), otherwise);
        }

        @Override
        public Biome[] func_201535_a(int x, int z, int width, int depth) {
            Biome[] out = new Biome[width * depth];
            java.util.Arrays.fill(out, cells);
            return out;
        }

        @Override
        public Biome[] getBiomeBlock(int x, int z, int width, int depth, boolean cached) {
            Biome[] out = new Biome[width * depth];
            for (int i = 0; i < out.length; i++) out[i] = (x + i % width & 1) == 0 ? even : odd;
            return out;
        }
    }

    @Test
    void cellsAndColumnsAskTheOldMethods() {
        Source source = new Source();
        assertSame(source.cells, source.getNoiseBiome(3, 16, -9));
        assertSame(source.even, source.getBiome(-38, 5));
        assertSame(source.odd, source.getBiome(-37, 5));
        assertSame(source.odd, source.cache.func_76839_e(-37, 5)[-37 & 15]);
    }
}
