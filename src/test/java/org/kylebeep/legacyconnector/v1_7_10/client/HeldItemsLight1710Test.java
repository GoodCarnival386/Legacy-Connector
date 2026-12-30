package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.FloatBuffer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The state the old ItemRenderer.renderItemInFirstPerson set before it drew, and left (RenderHelper on at its start, off at its end). */
class HeldItemsLight1710Test {
    @AfterEach
    void reset() {
        RenderContext.color(1, 1, 1, 1);
        RenderContext.resetState();
    }

    @Test
    void aHandDrawnAfterAMeshWithoutLightsIsLit() {
        RenderContext.setLighting(false);
        RenderContext.color(0.5F, 0.25F, 1.0F, 0.5F);
        RenderContext.beginHeldItems();
        assertTrue(RenderContext.isLightingEnabled());
        FloatBuffer colour = FloatBuffer.allocate(4);
        RenderContext.currentColor(colour);
        assertArrayEquals(new float[] {1, 1, 1, 1}, colour.array());
    }

    @Test
    void theLightsAreOffAfterIt() {
        RenderContext.beginHeldItems();
        RenderContext.endHeldItems();
        assertFalse(RenderContext.isLightingEnabled());
    }
}
