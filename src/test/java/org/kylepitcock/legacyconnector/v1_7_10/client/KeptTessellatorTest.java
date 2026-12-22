package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicReference;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import org.junit.jupiter.api.Test;

/** A renderer that keeps {@code Tessellator.instance} in a field draws into the block its chunk-meshing thread is capturing. */
class KeptTessellatorTest {
    @Test
    void keptTessellatorDrawsIntoTheCallingThreadsCapture() throws Exception {
        Tessellator kept = Tessellator.instance;
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread mesher = new Thread(() -> {
            RenderContext.Capture capture = RenderContext.beginCapture();
            try {
                Tessellator own = Tessellator.mcc$get$instance();
                assertNotSame(kept, own);
                own.startDrawingQuads(); // the layer starts the draw, as 1.7.10's chunk renderer did
                kept.addTranslation(2, 3, 4);
                kept.setColorRGBA_I(0x204060, 128);
                kept.setBrightness(200);
                kept.setNormal(0, 1, 0);
                kept.addVertexWithUV(0, 1, 0, 0, 0);
                kept.addVertexWithUV(0, 1, 1, 0, 1);
                kept.addVertexWithUV(1, 1, 1, 1, 1);
                kept.addVertexWithUV(1, 1, 0, 1, 0);
                assertEquals(32, Tessellator.mcc$get$rawBufferIndex(kept));
                assertEquals(32, Tessellator.mcc$get$rawBufferIndex(own));
                kept.addTranslation(-2, -3, -4);
                // Malisis' next(): ends the batch and starts another
                kept.draw();
                assertFalse(own.isDrawing);
                kept.startDrawingQuads();
                assertTrue(own.isDrawing);
                own.draw();
                assertEquals(1, capture.size());
                assertEquals(2, capture.get(0, 0, 0));
                assertEquals(4, capture.get(0, 0, 1));
                assertEquals(4, capture.get(0, 0, 2));
                assertEquals(0x80204060L, (long) capture.get(0, 0, 5));
                assertEquals(200, capture.get(0, 0, 6));
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                RenderContext.endCapture();
            }
        });
        mesher.start();
        mesher.join();
        if (failure.get() != null) throw new AssertionError(failure.get());
        assertFalse(kept.isDrawing);
    }
}
