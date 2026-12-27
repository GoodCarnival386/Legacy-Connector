package org.kylebeep.legacyconnector.compat.gtnhlib;

import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;

/**
 * GTNHLib's {@code TessellatorManager} on the threads that mesh chunks. Block renderers written for it take their Tessellator from its {@code get()}, which
 * throws off the main thread unless the caller put that thread into a mode of its own first ({@code enterLocalMode}: GTNHLib's way for a renderer on
 * another thread). While the layer lets a legacy renderer draw a block on a mesh thread, that thread is in the local mode, and what was drawn on the local
 * Tessellator goes into the same capture. Everywhere else the manager answers and throws as it always did. The class belongs to that mod, so it is reached
 * by name; without the mod nothing happens here.
 */
public final class MeshTessellator {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Render");
    private static final String NAME = "com.gtnewhorizon.gtnhlib.client.renderer.TessellatorManager";

    private static volatile MethodHandle enter, exit;

    private MeshTessellator() {}

    public static void register() {
        find(NAME, MeshTessellator.class.getClassLoader());
    }

    /** The manager's two methods, by their return types' names alone: its class is not started here. */
    static void find(String name, ClassLoader loader) {
        MethodHandle in = null, out = null;
        try {
            Class<?> manager = Class.forName(name, false, loader);
            var lookup = MethodHandles.publicLookup();
            for (var m : manager.getMethods()) {
                if (m.getParameterCount() != 0) continue;
                if (m.getName().equals("enterLocalMode") && Tessellator.class.isAssignableFrom(m.getReturnType())) {
                    in = lookup.unreflect(m).asType(MethodType.methodType(Tessellator.class));
                } else if (m.getName().equals("exitLocalMode") && m.getReturnType() == void.class) {
                    out = lookup.unreflect(m);
                }
            }
        } catch (ClassNotFoundException e) {
            // the mod is not here
        } catch (ReflectiveOperationException | LinkageError e) {
            LOG.debug("{} is not the class known here: {}", name, e.toString());
        }
        boolean both = in != null && out != null; // an older version without the mode: left as it is
        exit = both ? out : null;
        enter = both ? in : null;
    }

    /** Before a legacy renderer draws a block into a capture: the local Tessellator, drawing, or null (no such mod, or the thread that draws the game). */
    public static Tessellator begin() {
        MethodHandle in = enter;
        if (in == null || RenderSystem.isOnRenderThread()) return null;
        try {
            Tessellator local = (Tessellator) in.invokeExact();
            // as 1.7.10's chunk renderer handed it over
            if (!local.isDrawing) local.startDrawingQuads();
            local.setTranslation(0, 0, 0);
            return local;
        } catch (Throwable t) {
            enter = null;
            LOG.warn("The Tessellator of chunk threads could not be prepared; block renderers that ask for it fail", t);
            return null;
        }
    }

    /** After the renderer, still in the capture: what it drew on the local Tessellator joins the rest, and the thread leaves the mode. */
    public static void end(Tessellator local) {
        if (local == null) return;
        try {
            if (local.isDrawing) local.draw();
        } finally {
            try {
                exit.invokeExact();
            } catch (Throwable t) {
                LOG.warn("The Tessellator of a chunk thread could not be given back", t);
            }
        }
    }

    /** For the manager's own "main thread" (see the loader's GtnhlibMainThread1710): the thread that draws the game, whichever thread loads the class. */
    public static Thread drawingThread() {
        try {
            var field = RenderSystem.class.getDeclaredField("renderThread");
            field.setAccessible(true);
            if (field.get(null) instanceof Thread t) return t;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("The thread that draws is not known; {} takes the one that loads it", NAME, e);
        }
        return Thread.currentThread();
    }
}
