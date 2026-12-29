package org.kylebeep.legacyconnector.v1_15_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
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
        assertEquals(source.read.size() + 2, named.size());
    }

    @Test
    void theGamesSourceKeepsItsList() {
        Set<Biome> named = values(new LegacyOverworldSource1152(new LegacyOverworldSourceSettings1152(null)).possibleBiomes());
        assertTrue(named.contains(biome("plains")));
        assertFalse(named.contains(biome("end_barrens")));
    }
}
