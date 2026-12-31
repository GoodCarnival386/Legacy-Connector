package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152;

/** 1.13's {@code Biome.getBiome(number, fallback)}. */
class Biomes1132Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theBiomeOfAnOldNumber() {
        Biome plains = Biomes1152.registry().get(ResourceLocation.withDefaultNamespace("plains"));
        Biome desert = Biomes1132.biome(2, plains);
        assertEquals(ResourceLocation.withDefaultNamespace("desert"), Biomes1152.registry().getKey(desert));
        assertSame(plains, Biomes1132.biome(1, null));
    }

    @Test
    void aNumberWithoutABiome() {
        Biome plains = Biomes1152.registry().get(ResourceLocation.withDefaultNamespace("plains"));
        assertSame(plains, Biomes1132.biome(999999, plains));
        assertNull(Biomes1132.biome(999999, null));
    }
}
