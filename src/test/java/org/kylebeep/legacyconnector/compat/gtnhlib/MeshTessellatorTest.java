package org.kylebeep.legacyconnector.compat.gtnhlib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.concurrent.atomic.AtomicReference;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** A renderer that asks GTNHLib's manager for its Tessellator draws on a chunk thread, and only while the layer lets it draw a block. */
class MeshTessellatorTest {
    /** The manager's shape (GTNHLib 0.12.21): local mode per thread, else only the main thread gets one. */
    public static final class Manager {
        static final ThreadLocal<Tessellator> LOCAL = ThreadLocal.withInitial(Tessellator::new);
        static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

        public static Tessellator get() {
            if (ACTIVE.get()) return LOCAL.get();
            throw new IllegalStateException("Tried to get the Tessellator off the main thread when not capturing!");
        }

        public static Tessellator enterLocalMode() {
            ACTIVE.set(true);
            return LOCAL.get();
        }

        public static void exitLocalMode() {
            ACTIVE.set(false);
            LOCAL.get().isDrawing = false;
            LOCAL.get().reset();
        }
    }

    @AfterEach
    void forget() {
        MeshTessellator.register(); // the mod is not on the tests' class path
    }

    private interface Body {
        void run() throws Throwable;
    }

    private static void onMeshThread(Body body) throws Throwable {
        AtomicReference<Throwable> failed = new AtomicReference<>();
        Thread t = new Thread(() -> {
            try {
                body.run();
            } catch (Throwable e) {
                failed.set(e);
            }
        }, "mesh");
        t.start();
        t.join();
        if (failed.get() != null) throw failed.get();
    }

    @Test
    void whatIsDrawnOnTheLocalTessellatorJoinsTheCapture() throws Throwable {
        MeshTessellator.find(Manager.class.getName(), getClass().getClassLoader());
        onMeshThread(() -> {
            assertThrows(IllegalStateException.class, Manager::get, "not while no block is drawn");
            long[] quads = new long[1];
            RenderContext.beginCapture();
            try {
                Tessellator local = MeshTessellator.begin();
                assertNotNull(local);
                try {
                    Tessellator t = Manager.get();
                    assertSame(local, t);
                    assertTrue(t.isDrawing);
                    long before = RenderContext.quadCount();
                    for (int i = 0; i < 4; i++) t.addVertexWithUV(i & 1, i >> 1, 0, 0, 0);
                    MeshTessellator.end(local);
                    quads[0] = RenderContext.quadCount() - before;
                    local = null;
                } finally {
                    MeshTessellator.end(local);
                }
            } finally {
                RenderContext.endCapture();
            }
            assertEquals(1, quads[0]);
            assertFalse(Manager.LOCAL.get().isDrawing);
            assertThrows(IllegalStateException.class, Manager::get, "a wrong thread fails as before once the block is drawn");
        });
    }

    @Test
    void withoutTheModNothingHappens() throws Throwable {
        MeshTessellator.register();
        onMeshThread(() -> assertNull(MeshTessellator.begin()));
        MeshTessellator.end(null);
    }

    @Test
    void theDrawingThreadIsTheGamesWhicheverThreadAsks() throws Throwable {
        var field = RenderSystem.class.getDeclaredField("renderThread");
        field.setAccessible(true);
        Object before = field.get(null);
        Thread draws = new Thread(() -> {}, "Render thread");
        field.set(null, draws);
        try {
            onMeshThread(() -> assertSame(draws, MeshTessellator.drawingThread()));
        } finally {
            field.set(null, before);
        }
    }
}
