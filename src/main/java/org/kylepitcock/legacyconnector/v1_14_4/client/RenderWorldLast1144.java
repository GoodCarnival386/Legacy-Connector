package org.kylepitcock.legacyconnector.v1_14_4.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.LevelRenderer;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * Forge 28's {@code RenderWorldLastEvent}. It had no pose: the camera's rotation was in the GL model-view, where handlers drew with
 * {@code GlStateManager}. When 1.21.1's last stage comes the model-view is empty, so what they drew stood still in front of north, whatever way the player
 * looked. The event is posted with the rotation in the model-view. From 1.15 on the event has a pose ({@code RenderLevelLast1182}) and the model-view was empty.
 */
public class RenderWorldLast1144 extends Event {
    private final LevelRenderer context;
    private final float partialTicks;

    public RenderWorldLast1144(LevelRenderer context, float partialTicks) {
        this.context = context;
        this.partialTicks = partialTicks;
    }

    public LevelRenderer getContext() {
        return context;
    }

    public float getPartialTicks() {
        return partialTicks;
    }

    /** Called at the end of the level ({@code AFTER_LEVEL}). */
    public static void post(RenderLevelStageEvent e, float partialTicks) {
        turned(e.getModelViewMatrix(), () -> NeoForge.EVENT_BUS.post(new RenderWorldLast1144(e.getLevelRenderer(), partialTicks)));
    }

    /** Runs {@code draw} with {@code rotation} as the model-view. */
    public static void turned(Matrix4f rotation, Runnable draw) {
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(rotation);
        RenderSystem.applyModelViewMatrix();
        try {
            draw.run();
        } finally {
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }
}
