package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.renderer.RenderType;
import org.junit.jupiter.api.Test;

/** Forge 36's current render layer (loss row 17): a per-thread value that the per-layer draws set and put back. */
class RenderLayer1165Test {
    @Test
    void layerIsPerThreadAndPutBackAfterADraw() throws Exception {
        RenderType solid = RenderType.solid();
        RenderType cutout = RenderType.cutout();
        assertNull(Render1165.getRenderLayer(), "null outside a per-layer draw");
        RenderType before = Render1165.enterRenderLayer(solid);
        assertNull(before);
        assertSame(solid, Render1165.getRenderLayer());
        // a draw inside a draw (an item drawn from a block's draw code) puts the outer layer back
        RenderType inner = Render1165.enterRenderLayer(cutout);
        assertSame(cutout, Render1165.getRenderLayer());
        Render1165.setRenderLayer(inner);
        assertSame(solid, Render1165.getRenderLayer());
        AtomicReference<RenderType> other = new AtomicReference<>(cutout);
        Thread t = new Thread(() -> other.set(Render1165.getRenderLayer()));
        t.start();
        t.join();
        assertNull(other.get(), "another thread (a section compile worker) has its own");
        Render1165.setRenderLayer(before);
        assertNull(Render1165.getRenderLayer());
    }
}
