package org.kylepitcock.legacyconnector.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL30;

/**
 * The depth buffer as {@code RenderWorldLastEvent} found it up to 1.12.2: those versions drew the translucent blocks with depth writes off
 * ({@code depthMask(false)} before the layer), so what a mod drew last showed through water, glass and its own see-through blocks. 1.21.1 writes the depth of
 * that layer, and anything drawn last behind it was gone (a beam of particles inside a see-through barrier). The depth is kept right before the layer, given to
 * the old event's handlers and taken back after them, so nothing else of the frame sees a difference. Costs nothing while no mod listens to that event.
 * Render thread only.
 */
public final class WorldLastDepth {
    private static RenderTarget before, after;
    /** Handlers ran since the last layer: one frame passes before the first copy. */
    private static boolean asked;
    /** {@link #before} holds this frame's depth. */
    private static boolean kept;

    private WorldLastDepth() {}

    /** Right before the translucent blocks are drawn. */
    public static void beforeTranslucent() {
        kept = false;
        if (!asked) return;
        asked = false;
        if (Minecraft.useShaderTransparency()) return; // that layer has a target of its own there, and the main depth stays without it
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        // a shader pack or a second view draws the level elsewhere
        if (!main.useDepth || GlStateManager._getInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != main.frameBufferId) return;
        before = matching(before, main);
        copy(main, before, main);
        kept = true;
    }

    /** Runs the old event's handlers on the depth from before the translucent blocks. */
    public static void run(Runnable handlers) {
        asked = true;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (!kept || !matches(before, main)) {
            handlers.run();
            return;
        }
        after = matching(after, main);
        copy(main, after, main);
        copy(before, main, main);
        try {
            handlers.run();
        } finally {
            if (matches(after, main)) copy(after, main, main);
        }
    }

    private static boolean matches(RenderTarget copy, RenderTarget main) {
        return copy != null && copy.width == main.width && copy.height == main.height && copy.isStencilEnabled() == main.isStencilEnabled();
    }

    /** A target whose depth can be copied from and to the main one: same size and same depth format. */
    private static RenderTarget matching(RenderTarget copy, RenderTarget main) {
        if (matches(copy, main)) return copy;
        if (copy != null) copy.destroyBuffers();
        RenderTarget made = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        if (main.isStencilEnabled()) made.enableStencil();
        return made;
    }

    private static void copy(RenderTarget from, RenderTarget to, RenderTarget bound) {
        RenderSystem.assertOnRenderThread();
        to.copyDepthFrom(from); // leaves no framebuffer bound
        bound.bindWrite(false);
    }
}
