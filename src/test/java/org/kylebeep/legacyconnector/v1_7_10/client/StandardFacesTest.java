package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import org.junit.jupiter.api.Test;

/**
 * Only a standard block's faces get corner shading. A block renderer draws in one batch that ends after it returned: the mark has to be the one that was
 * set when each face was drawn, not the one at the end of the batch (every custom drawn ore was flat).
 */
class StandardFacesTest {
    private static void face(Tessellator t, double z) {
        t.addVertexWithUV(0, 0, z, 0, 0);
        t.addVertexWithUV(0, 1, z, 0, 1);
        t.addVertexWithUV(1, 1, z, 1, 1);
        t.addVertexWithUV(1, 0, z, 1, 0);
    }

    @Test
    void aFaceKeepsTheMarkItWasDrawnWith() {
        Tessellator t = Tessellator.mcc$get$instance();
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            t.startDrawingQuads();
            boolean before = t.mcc$standardFaces(true);
            face(t, 0);
            t.mcc$standardFaces(before);
            face(t, 1);
            t.draw();
        } finally {
            t.mcc$reset();
            RenderContext.endCapture();
        }
        assertTrue(capture.smooth(0), "drawn as a standard block's face");
        assertFalse(capture.smooth(1), "drawn by the renderer itself");
    }
}
