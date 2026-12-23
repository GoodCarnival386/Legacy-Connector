package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_20_1.ForgeApiTailClient1201;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What 1.20.1 handed out and 1.21.1 answers null or leaves out: a mesh without vertices, and the camera's rotation after the level. */
class EmptyMeshAndLevelPose1201Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aMeshWithoutVerticesCanBeRead() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        builder.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR);
        MeshData mesh = builder.end();
        assertNull(mesh);
        assertTrue(MixinTargetCompat.meshIsEmpty(mesh));
        assertEquals(0, MixinTargetCompat.meshVertexBuffer(mesh).remaining());
        assertEquals(0, MixinTargetCompat.meshIndexBuffer(mesh).remaining());
        MeshData.DrawState state = MixinTargetCompat.meshDrawState(mesh);
        assertEquals(0, state.vertexCount());
        assertSame(DefaultVertexFormat.POSITION_COLOR, state.format());
        assertSame(VertexFormat.Mode.LINES, state.mode());
        MixinTargetCompat.meshClose(mesh);
    }

    @Test
    void theStageAfterTheLevelHasTheCamerasRotation() {
        // looking south: what is in front of the player (+Z) lies along -Z of the view
        Matrix4f view = new Matrix4f().rotationY((float) Math.PI);
        RenderLevelStageEvent event = event(RenderLevelStageEvent.Stage.AFTER_LEVEL, null, view);
        PoseStack pose = ForgeApiTailClient1201.levelStagePose(event);
        assertEquals(-5, pose.last().pose().transformPosition(new Vector3f(0, 0, 5)).z, 1.0E-4);
        // push and pop of one listener meet the same stack; the event's own is not changed for native mods
        assertSame(pose, ForgeApiTailClient1201.levelStagePose(event));
        assertEquals(new Matrix4f(), event.getPoseStack().last().pose());
        assertNotSame(pose, ForgeApiTailClient1201.levelStagePose(event(RenderLevelStageEvent.Stage.AFTER_LEVEL, null, view)));
    }

    @Test
    void theOtherStagesAndAPoseAModFilledStay() {
        Matrix4f view = new Matrix4f().rotationY(1);
        RenderLevelStageEvent during = event(RenderLevelStageEvent.Stage.AFTER_PARTICLES, null, view);
        assertSame(during.getPoseStack(), ForgeApiTailClient1201.levelStagePose(during));
        PoseStack filled = new PoseStack();
        filled.mulPose(view);
        assertSame(filled, ForgeApiTailClient1201.levelStagePose(event(RenderLevelStageEvent.Stage.AFTER_LEVEL, filled, view)));
    }

    private static RenderLevelStageEvent event(RenderLevelStageEvent.Stage stage, PoseStack pose, Matrix4f view) {
        return new RenderLevelStageEvent(stage, null, pose, view, new Matrix4f(), 0, null, null, null);
    }
}
