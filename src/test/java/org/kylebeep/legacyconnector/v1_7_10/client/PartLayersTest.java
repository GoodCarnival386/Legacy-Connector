package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Only model parts with a layer exactly on them that goes another way are kept from a renderer mod's own way of writing boxes. */
class PartLayersTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Runnable part1710(float grow) {
        var part = new legacyconnector.v1_7_10.net.minecraft.client.model.ModelRenderer(new legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase() {});
        part.addBox(-4, 0, -2, 8, 12, 4, grow);
        part.rotateAngleX = 0.3F;
        return () -> part.render(0.0625F);
    }

    private static Runnable part1122(float grow) {
        var part = new legacyconnector.v1_12_2.net.minecraft.client.model.ModelRenderer(new legacyconnector.v1_12_2.net.minecraft.client.model.ModelBase() {});
        part.addBox(-4, 0, -2, 8, 12, 4, grow);
        part.rotateAngleX = 0.3F;
        return () -> part.render(0.0625F);
    }

    private static final List<Function<Float, Runnable>> PARTS = List.of(PartLayersTest::part1710, PartLayersTest::part1122);

    /** Without GL_LIGHTING the boxes go through a buffer of ours. */
    private static void unlit(Runnable draw) {
        RenderContext.setLighting(false);
        draw.run();
        RenderContext.setLighting(true);
    }

    /** The ways the corners of one object took: "fast" the renderer mod's, "ours" through a buffer of ours, "game" kept from the fast one. */
    private static String ways(Runnable object) {
        var ways = new TreeSet<String>();
        MultiBufferSource buffers = type -> new Writing(ways);
        RenderContext.beginWorld(new PoseStack(), buffers, 0, OverlayTexture.NO_OVERLAY);
        try {
            object.run();
        } finally {
            RenderContext.end();
        }
        KeptDraw.nextFrame();
        return String.join(" ", ways);
    }

    @Test
    void aModelDrawnOnceStaysFast() {
        for (var make : PARTS) {
            Runnable part = make.apply(0F);
            for (int frame = 0; frame < 4; frame++) assertEquals("fast", ways(part));
        }
    }

    /** Eyes that glow by blending and brightness alone take the same way as the body under them. */
    @Test
    void layersThatGoTheSameWayStayFast() {
        for (var make : PARTS) {
            Runnable body = make.apply(0F), eyes = make.apply(0F);
            for (int frame = 0; frame < 4; frame++) {
                assertEquals("fast", ways(() -> {
                    body.run();
                    RenderContext.setBlend(true);
                    RenderContext.setBlendFunc(770, 1);
                    eyes.run();
                    RenderContext.setBlend(false);
                    RenderContext.setBlendFunc(770, 771);
                }));
            }
        }
    }

    @Test
    void twoLayersInOnePlaceEndUpAlike() {
        for (var make : PARTS) {
            Runnable part = make.apply(0F), second = make.apply(0F);
            for (Runnable layer : List.of(part, second)) { // the same model again, or one of its own as 1.7.10's render passes had
                Runnable object = () -> {
                    part.run();
                    unlit(layer);
                };
                ways(object);
                ways(object);
                ways(object);
                assertEquals("game ours", ways(object));
            }
        }
    }

    @Test
    void theOrderOfTheLayersDoesNotMatter() {
        for (var make : PARTS) {
            Runnable part = make.apply(0F);
            Runnable object = () -> {
                unlit(part);
                part.run();
            };
            ways(object);
            ways(object);
            ways(object);
            assertEquals("game ours", ways(object));
        }
    }

    @Test
    void layersInDifferentPlacesStayFast() {
        for (var make : PARTS) {
            Runnable part = make.apply(0F), larger = make.apply(0.5F), aside = make.apply(0F);
            for (int frame = 0; frame < 4; frame++) {
                assertEquals("fast ours", ways(() -> {
                    part.run();
                    unlit(larger);
                    RenderContext.push();
                    RenderContext.translate(1F, 0F, 0F);
                    unlit(aside);
                    RenderContext.pop();
                }));
            }
        }
    }

    /** Comparing places costs more than the fast way saves: nothing is compared for a part drawn alone, and only for a few frames beside other layers. */
    @Test
    void placesAreComparedForAFewFramesOnly() {
        int[] compared = new int[2];
        PartLayers fast = new PartLayers(to -> {
            compared[0]++;
            to.box(0, 0, 0, 1, 1, 1, 0);
        }), beside = new PartLayers(to -> {
            compared[1]++;
            to.box(5, 0, 0, 6, 1, 1, 0);
        });
        var watch = new PartLayers.Watch();
        var pose = new org.joml.Matrix4f();
        for (int frame = 0; frame < 20; frame++) {
            for (int mob = 0; mob < 3; mob++) {
                watch.drawn(fast, pose, true);
                watch.end();
            }
            KeptDraw.nextFrame();
        }
        assertEquals(0, compared[0]);
        for (int frame = 0; frame < 100; frame++) {
            watch.drawn(fast, pose, true);
            watch.drawn(beside, pose, false);
            watch.end();
            KeptDraw.nextFrame();
        }
        assertEquals(9, compared[0], "eight looks, each until the next is drawn, and one frame more");
        assertEquals(9, compared[1]);
        for (int frame = 0; frame < 20; frame++) { // made anew for every frame
            watch.drawn(fast, pose, true);
            watch.drawn(new PartLayers(to -> compared[1]++), pose, false);
            watch.end();
            KeptDraw.nextFrame();
        }
        assertEquals(9, compared[0]);
        assertEquals(9, compared[1]);
    }

    /** Armor knows its overlay and its glint before the first layer: right from the first frame. */
    @Test
    void layersKnownInAdvanceAreAlikeAtOnce() {
        for (var make : PARTS) {
            Runnable part = make.apply(0F);
            assertEquals("game ours", ways(() -> {
                RenderContext.setLayersMatch(true);
                part.run();
                unlit(part);
                RenderContext.setLayersMatch(false);
            }));
            assertEquals("fast", ways(part));
        }
    }

    /** As Sodium's VertexBufferWriter. */
    private interface Writer {}

    private record Writing(java.util.Set<String> ways) implements VertexConsumer, Writer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            ways.add(StackWalker.getInstance().walk(frames -> {
                var names = frames.map(StackWalker.StackFrame::getClassName).toList();
                return names.stream().anyMatch(n -> n.endsWith(".CornerByCorner")) ? "game" : names.stream().anyMatch(n -> n.endsWith("NormalConsumer")) ? "ours" : "fast";
            }));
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
