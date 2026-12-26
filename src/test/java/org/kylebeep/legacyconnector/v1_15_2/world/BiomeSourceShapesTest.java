package org.kylebeep.legacyconnector.v1_15_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The game asks a mod's biome source for a cell; the mod wrote 1.15's question for it, or one of the two of 1.14.4. */
class BiomeSourceShapesTest {
    private static final List<String> ASKED = new ArrayList<>();

    /** BiomeSource reads the registries when it loads: without a started game they stay broken for every later test of the run. */
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void whicheverQuestionTheModWroteIsAsked() {
        ASKED.clear();
        new LegacyBiomeSource1152() {
            @Override
            public Biome getBiome(int x, int z) {
                ASKED.add("column " + x + " " + z);
                return null;
            }
        }.getNoiseBiome(3, 16, -2);
        new LegacyBiomeSource1152() {
            @Override
            public Biome getNoiseBiome(int x, int z) {
                ASKED.add("cell " + x + " " + z);
                return null;
            }
        }.getNoiseBiome(3, 16, -2);
        new LegacyBiomeSource1152(Set.of()) {
            @Override
            public Biome getNoiseBiome(int x, int y, int z) {
                ASKED.add("1.15 " + x + " " + y + " " + z);
                return null;
            }
        }.getBiome(12, -8);
        assertEquals(List.of("column 12 -8", "cell 3 -2", "1.15 3 16 -2"), ASKED);
    }
}
