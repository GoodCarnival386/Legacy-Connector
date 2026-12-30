package org.kylebeep.legacyconnector.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.kylebeep.legacyconnector.compat.IrisState;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * Render pass 1 of legacy entity and tile entity renderers. The old games drew it after the translucent terrain with depth writes off.
 * Depth writes off alone does not work here: the water and everything solid drawn later would paint over it. So the pass is kept and
 * drawn after the level's weather. Where it cannot be kept (a screen, a shader pack, a glow outline, a moving structure's own buffers,
 * Fabulous graphics) it is drawn at once with the state left as it was. Render thread only.
 */
public final class LatePasses {
    private static final SecondPasses.Collector COLLECTOR = new SecondPasses.Collector();
    private static boolean installed, running;

    private LatePasses() {}

    /** Whether the kept passes are being drawn: the renderer draws its pass 1 only. */
    public static boolean running() {
        return running;
    }

    /** Whether a pass 1 drawn into {@code buffers} now is to be kept with {@link #add} instead. */
    public static boolean defers(MultiBufferSource buffers) {
        if (running) return false;
        if (!installed) {
            installed = true; // the first frame goes without
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LatePasses::onStage);
        }
        return COLLECTOR.collecting() && !IrisState.overridingShaders() && buffers == Minecraft.getInstance().renderBuffers().bufferSource();
    }

    /** Keeps the pass of {@code owner}; {@code pose} is the one its renderer was given. */
    public static void add(Object owner, PoseStack pose, SecondPasses.Pass pass) {
        COLLECTOR.add(owner, pose, RenderSystem.getModelViewMatrix(), pass);
    }

    /** Runs {@code draw} as the late pass. */
    public static void late(Runnable draw) {
        boolean previous = running;
        running = true;
        try {
            draw.run();
        } finally {
            running = previous;
        }
    }

    /**
     * The state a renderer's pass 1 starts with, inside its render context: no depth writes; {@code blend}: 1.12 had blending on,
     * 1.7.10 only with fast graphics (the fancy water pass switched it off).
     */
    public static void state(boolean blend) {
        RenderContext.setDepthWrite(false);
        RenderContext.setBlend(blend);
    }

    public static boolean fastGraphics() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.options != null && mc.options.graphicsMode().get() == GraphicsStatus.FAST;
    }

    static void onStage(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            // Fabulous graphics draw the weather into a picture of its own without the world's depth, and mixing the pictures clears the main one's:
            // nothing drawn from there on is hidden or shown rightly
            if (!Minecraft.useShaderTransparency()) COLLECTOR.start();
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            List<SecondPasses.Kept> passes = COLLECTOR.finish(RenderSystem.getModelViewMatrix());
            if (!passes.isEmpty()) run(passes);
        }
    }

    private static void run(List<SecondPasses.Kept> passes) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        buffers.endBatch();
        late(() -> {
            for (SecondPasses.Kept k : passes) k.pass().draw(k.pose(), buffers);
        });
        buffers.endBatch();
    }
}
