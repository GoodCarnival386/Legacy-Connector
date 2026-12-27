package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.WorldRenderer;
import org.junit.jupiter.api.Test;

/** Forge 1.7.10's events around a section's rebuild. */
class SectionEvents1710Test {
    @Test
    void theRendererOfASectionBeingBuiltKnowsItsPlaceAndMarksNothing() {
        var r = WorldRenderer.mcc$building(null, 1040, 64, -32);
        assertEquals(1040, r.posX);
        assertEquals(64, r.posY);
        assertEquals(-32, r.posZ);
        assertEquals(1040 & 1023, r.posXClip);
        assertEquals(-32 - (-32 & 1023), r.posZMinus);
        assertFalse(r.needsUpdate);
    }
}
