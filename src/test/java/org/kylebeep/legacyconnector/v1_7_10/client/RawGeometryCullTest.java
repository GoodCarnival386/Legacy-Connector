package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Raw geometry of a tile entity's renderer follows the GL_CULL_FACE the old game had on there: doors of two cubes flickered (#667). */
class RawGeometryCullTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Vertices drawn with and without culling by {@code draw} in a world context. */
    private static Map<String, Integer> drawn(Runnable draw) {
        Map<String, Integer> count = new TreeMap<>();
        MultiBufferSource buffers = type -> new Counter(count, type.toString().contains("legacy_cull_1029_2305") ? "culled" : "both");
        RenderContext.beginWorld(new PoseStack(), buffers, 0, OverlayTexture.NO_OVERLAY);
        try {
            draw.run();
        } finally {
            RenderContext.end();
        }
        return count;
    }

    private static void quad() {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3f(0, 0, 0);
        GL11.glVertex3f(1, 0, 0);
        GL11.glVertex3f(1, 1, 0);
        GL11.glVertex3f(0, 1, 0);
        GL11.glEnd();
    }

    @Test
    void aTileRendererThatSetsNothingShowsTheFrontOfItsQuads() {
        assertEquals(Map.of("culled", 4), drawn(() -> {
            RenderContext.startCulled();
            quad();
        }));
        // blended, as the doors are
        assertEquals(Map.of("culled", 4), drawn(() -> {
            RenderContext.startCulled();
            RenderContext.setBlend(true);
            quad();
            RenderContext.setBlend(false);
        }));
        // saved and put back around the draw
        assertEquals(Map.of("culled", 4), drawn(() -> {
            RenderContext.startCulled();
            RenderContext.pushAttrib(0x2000 /* GL_ENABLE_BIT */);
            RenderContext.setCull(false);
            RenderContext.popAttrib();
            quad();
        }));
    }

    @Test
    void anItemDrawnByATileRendererLeavesItsCullingAlone() {
        assertEquals(Map.of("culled", 4), drawn(() -> {
            RenderContext.startCulled();
            int outer = RenderContext.saveCull();
            RenderContext.setCull(false); // the item's own start state
            RenderContext.restoreCull(outer);
            quad();
        }));
    }

    @Test
    void aRendererThatSwitchedCullingOffShowsBothSides() {
        assertEquals(Map.of("both", 4), drawn(() -> {
            RenderContext.startCulled();
            RenderContext.setCull(false);
            quad();
        }));
        assertEquals(Map.of("both", 4), drawn(RawGeometryCullTest::quad)); // a context that does not start with it
    }

    @Test
    void aQuadThatStandsForALineIsNotCulled() {
        assertEquals(Map.of("both", 4, "culled", 4), drawn(() -> {
            RenderContext.startCulled();
            RenderContext.unculled(RawGeometryCullTest::quad);
            quad();
        }));
    }

    record Counter(Map<String, Integer> count, String key) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            count.merge(key, 1, Integer::sum);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
