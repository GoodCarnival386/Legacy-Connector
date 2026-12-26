package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.renderer.BiomeColors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A client world finds its colour caches by the resolver object (ClientLevel.tintCaches): only the game's own ones have one. */
class BlockTintResolver1710Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aClientIsAskedWithTheGamesResolvers() {
        assertSame(BiomeColors.GRASS_COLOR_RESOLVER, BlockAccessView.resolver(0, true));
        assertSame(BiomeColors.FOLIAGE_COLOR_RESOLVER, BlockAccessView.resolver(1, true));
    }

    @Test
    void aServerHasTheSameColours() {
        var biome = new net.minecraft.world.level.biome.Biome.BiomeBuilder().hasPrecipitation(false).temperature(2.0F).downfall(0.0F)
                .specialEffects(new net.minecraft.world.level.biome.BiomeSpecialEffects.Builder().fogColor(1).waterColor(2).waterFogColor(3).skyColor(4)
                        .grassColorOverride(0x90814D).foliageColorOverride(0x9E814D).build())
                .mobSpawnSettings(net.minecraft.world.level.biome.MobSpawnSettings.EMPTY).generationSettings(net.minecraft.world.level.biome.BiomeGenerationSettings.EMPTY).build();
        assertEquals(0x90814D, BlockAccessView.resolver(0, false).getColor(biome, 5, 7));
        assertEquals(0x9E814D, BlockAccessView.resolver(1, false).getColor(biome, 5, 7));
    }
}
