package org.kylepitcock.legacyconnector.v1_12_2.dimension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.world.WorldProviderSurface;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import org.junit.jupiter.api.Test;
import testmod1122.OwnHooks;

/** Only a mod's provider that declares a hook is asked it. */
class ProviderHooks1122Test {
    @Test
    void theProvidersOwnHooksAreFound() {
        assertTrue(DimensionTime1122.declares(OwnHooks.DryProvider.class, "setAllowedSpawnTypes", boolean.class, boolean.class));
        assertTrue(DimensionTime1122.declares(OwnHooks.DryProvider.class, "canDoLightning", Chunk.class));
        assertTrue(DimensionTime1122.declares(OwnHooks.DryProvider.class, "canDoRainSnowIce", Chunk.class));
        assertFalse(DimensionTime1122.declares(OwnHooks.DryProvider.class, "updateWeather"));
        assertFalse(DimensionTime1122.declares(WorldProviderSurface.class, "canDoRainSnowIce", Chunk.class));
    }
}
