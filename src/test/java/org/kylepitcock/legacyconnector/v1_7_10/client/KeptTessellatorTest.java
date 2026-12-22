package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import org.junit.jupiter.api.Test;

/** A renderer that kept {@code Tessellator.instance} in a field draws into the capture of the thread that calls it. */
class KeptTessellatorTest {
    private static void quad(Tessellator t, int lowerAlpha) {
        t.setColorRGBA_I(0x102030, 255);
        t.addVertexWithUV(0, 1, 0, 0, 0);
        t.addVertexWithUV(1, 1, 0, 1, 0);
        t.setColorRGBA_I(0x102030, lowerAlpha);
        t.addVertexWithUV(1, 0, 0, 1, 1);
        t.addVertexWithUV(0, 0, 0, 0, 1);
    }

    @Test
    void theKeptObjectDrawsIntoTheCallingThreadsCapture() {
        Tessellator kept = Tessellator.instance;
        RenderContext.Capture capture = RenderContext.beginCapture();
        Tessellator own = Tessellator.mcc$get$instance();
        try {
            assertNotSame(kept, own);
            own.startDrawingQuads();
            kept.addTranslation(5, 0, 0);
            quad(kept, 0);
            kept.addTranslation(-5, 0, 0);
            assertFalse(kept.isDrawing, "the render thread's object is untouched");
            own.draw();
            assertEquals(1, capture.size());
            assertEquals(5, capture.get(0, 0, 0));
            assertEquals(0xFF102030L, (long) capture.get(0, 0, 5));
            assertEquals(0x00102030L, (long) capture.get(0, 2, 5), "a corner's own alpha is kept");
        } finally {
            own.mcc$reset();
            own.setTranslation(0, 0, 0);
            RenderContext.endCapture();
        }
    }

    @Test
    void aNewDrawOnTheKeptObjectEndsTheOpenOne() {
        Tessellator kept = Tessellator.instance;
        RenderContext.Capture capture = RenderContext.beginCapture();
        Tessellator own = Tessellator.mcc$get$instance();
        try {
            own.startDrawingQuads();
            quad(kept, 255);
            kept.startDrawingQuads();
            quad(kept, 255);
            assertTrue(own.isDrawing);
            own.draw();
            assertEquals(2, capture.size());
        } finally {
            own.mcc$reset();
            RenderContext.endCapture();
        }
    }
}
