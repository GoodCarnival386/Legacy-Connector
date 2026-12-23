package org.kylepitcock.legacyconnector.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * From 1.9 to 1.14 an entity renderer could ask for a second pass ({@code isMultipass}, {@code renderMultipass}; Mojang: {@code hasSecondPass},
 * {@code renderSecondPass}), which the game ran after every entity had been drawn: a boat keeps the water out of its hull there, other mods draw the see-through
 * parts of a vehicle. 1.15 dropped it. The passes asked for while the level's entities are drawn are kept and run after the block entities, before the water.
 * Render thread only.
 */
public final class SecondPasses {
    /** One entity's second pass, with the pose its first one had. */
    public interface Pass {
        void draw(PoseStack pose, MultiBufferSource buffers);
    }

    private record Kept(PoseStack pose, Matrix4f view, Pass pass) {}

    /** By entity: a shader pack's shadow pass draws the entity too, before the view does. */
    private static final Map<Entity, Kept> KEPT = new LinkedHashMap<>();
    private static boolean installed;
    private static boolean collecting;

    private SecondPasses() {}

    /** Keeps the pass for the end of the entities; nothing outside the drawing of a level (a GUI had no second pass). */
    public static void add(Entity entity, PoseStack pose, Pass pass) {
        if (!installed) {
            installed = true; // the first frame goes without
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SecondPasses::onStage);
        }
        if (collecting) KEPT.put(entity, new Kept(copy(pose), new Matrix4f(RenderSystem.getModelViewMatrix()), pass));
    }

    static PoseStack copy(PoseStack pose) {
        PoseStack copy = new PoseStack();
        copy.last().pose().set(pose.last().pose());
        copy.last().normal().set(pose.last().normal());
        return copy;
    }

    private static void onStage(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            KEPT.clear();
            collecting = true;
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            collecting = false;
            if (!KEPT.isEmpty()) run();
        }
    }

    private static void run() {
        var kept = new java.util.ArrayList<>(KEPT.values());
        KEPT.clear();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        buffers.endLastBatch();
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix());
        for (Kept k : kept) {
            // drawn in the shadow pass only: the entity is not in view
            if (k.view().equals(view, 1.0E-4F)) k.pass().draw(k.pose(), buffers);
        }
        buffers.endLastBatch();
    }
}
