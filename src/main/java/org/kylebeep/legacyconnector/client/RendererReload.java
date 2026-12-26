package org.kylebeep.legacyconnector.client;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * A legacy mod's "rebuild every chunk" ({@code RenderGlobal.loadRenderers}). A renderer that asks for it while it draws has the turn of the legacy
 * renderers, and the modern reload may wait for the chunk builder threads to end (Sodium joins them), one of which can be waiting for that same turn:
 * the game would stand still. So such a request, and one from another thread, waits for the render thread's next task; any other runs at once.
 */
public final class RendererReload {
    /** Number of the newest request that waits. */
    private static final AtomicInteger NEWEST = new AtomicInteger();

    private RendererReload() {}

    public static void request() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        boolean now = mc.isSameThread() && !org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.active()
                && !org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.holdsTurn();
        request(now, mc::tell, () -> {
            if (mc.levelRenderer != null) mc.levelRenderer.allChanged();
        });
    }

    /** Several requests that wait are one reload: the newest one's. The game drops waiting tasks when a world is left; the next request still runs. */
    static void request(boolean now, Consumer<Runnable> later, Runnable reload) {
        if (now) {
            reload.run();
            return;
        }
        int number = NEWEST.incrementAndGet();
        later.accept(() -> {
            if (NEWEST.get() == number) reload.run();
        });
    }
}
