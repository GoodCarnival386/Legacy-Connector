package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.material.FogType;
import org.junit.jupiter.api.Test;

/**
 * Forge 36 posted {@code RenderFogEvent} at the end of vanilla 1.16.5's linear fog branch only: not under water (exp2, no event) and not after a
 * cancelled {@code FogDensity} (the branches were skipped; {@code FogDensity1165} posts it only when not cancelled).
 */
class RenderFogEvent1165Test {
    @Test
    void postedOutsideWaterOnly() {
        assertFalse(RenderFogEvent1165.postedFor(FogType.WATER), "vanilla's water fog was exp2 and posted nothing");
        assertTrue(RenderFogEvent1165.postedFor(FogType.NONE));
        assertTrue(RenderFogEvent1165.postedFor(FogType.LAVA), "lava was in the linear branch");
        assertTrue(RenderFogEvent1165.postedFor(FogType.POWDER_SNOW), "linear fog in 1.21.1, as everything but water in 1.16");
    }
}
