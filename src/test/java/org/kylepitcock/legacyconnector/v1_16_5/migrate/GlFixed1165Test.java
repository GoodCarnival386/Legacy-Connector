package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** Forge 36's last lightmap coordinates and 1.16's fog state (GlFixed1165). */
class GlFixed1165Test {
    @Test
    void theLastLightmapCoordinatesAreKept() {
        GlFixed1165.multiTexCoord2f(0x84C1, 240.0F, 120.0F);
        GlFixed1165.multiTexCoord2f(0x84C0, 1.0F, 1.0F);
        assertEquals(240.0F, GlFixed1165.lastBrightnessX());
        assertEquals(120.0F, GlFixed1165.lastBrightnessY());
        assertFalse(new FogState1165().enable.enabled);
    }
}
