package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10's sizes of an IItemRenderer's item in a frame; the modern frame halves the item and applies the model's fixed scale. */
class FramedItemSize1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static float drawn(boolean cube, float fixed) {
        return 0.5F * fixed * LegacyItemRenderer.frameScale(null, cube, fixed);
    }

    @Test
    void aCubeRendererIsAsLargeAsBefore() {
        assertEquals(0.625F, drawn(true, 1.0F), 1.0E-6F);
        assertEquals(0.625F, drawn(true, 0.5F), 1.0E-6F);
    }

    @Test
    void aFlatOneStaysHalf() {
        assertEquals(0.5F, drawn(false, 1.0F), 1.0E-6F);
    }
}
