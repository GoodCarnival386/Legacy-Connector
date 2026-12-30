package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A display list holds no lightmap coordinates unless the mod gave them: a model compiled in daylight is dark in a cave. */
class DisplayListLightTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final int DAY = 15 << 20, CAVE = 2 << 4;

    /** Runs {@code body} in a world frame of this light and returns the light written for each vertex. */
    private static List<Integer> lights(int light, Runnable body) {
        List<Integer> out = new ArrayList<>();
        VertexConsumer recorder = (VertexConsumer) java.lang.reflect.Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(), new Class<?>[] {VertexConsumer.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("setLight")) out.add((Integer) args[0]);
                    return VertexConsumer.class.isAssignableFrom(method.getReturnType()) ? proxy : null;
                });
        RenderContext.beginWorld(new PoseStack(), type -> recorder, light, OverlayTexture.NO_OVERLAY);
        try {
            RenderContext.bindTexture(ResourceLocation.withDefaultNamespace("textures/block/stone.png"));
            body.run();
        } finally {
            RenderContext.setForcedLight(-1);
            RenderContext.end();
        }
        return out;
    }

    private static LegacyVertices.Snapshot quad(Integer own) {
        LegacyVertices v = new LegacyVertices();
        v.begin(LegacyVertices.GL_QUADS);
        if (own != null) v.light(own);
        v.vertex(0, 0, -3);
        v.vertex(1, 0, -3);
        v.vertex(1, 1, -3);
        v.vertex(0, 1, -3);
        return v.take();
    }

    private static List<Integer> four(int light) {
        return List.of(light, light, light, light);
    }

    @Test
    void aKeptDrawTakesTheLightOfTheCall() {
        LegacyVertices.Snapshot[] kept = new LegacyVertices.Snapshot[1];
        lights(DAY, () -> kept[0] = quad(null));
        for (int call = 0; call < 3; call++) { // written out first, from its compiled quads after that
            assertEquals(four(CAVE), lights(CAVE, () -> LegacyVertices.emit(kept[0])), "call " + call);
        }
    }

    @Test
    void aKeptDrawKeepsTheLightItWasGiven() {
        LegacyVertices.Snapshot[] kept = new LegacyVertices.Snapshot[1];
        lights(DAY, () -> kept[0] = quad(DAY));
        assertEquals(four(DAY), lights(CAVE, () -> LegacyVertices.emit(kept[0])));
    }

    @Test
    void theLightmapSetInsideAListIsPartOfIt() {
        int list = DisplayLists.generate(1);
        lights(CAVE, () -> {
            DisplayLists.begin(list, DisplayLists.GL_COMPILE);
            try {
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
                LegacyVertices.Snapshot draw = quad(null);
                DisplayLists.record(() -> LegacyVertices.emit(draw));
            } finally {
                DisplayLists.end();
            }
        });
        DisplayLists.setBake(false); // baking needs a graphics context
        try {
            assertEquals(four(240 | 240 << 16), lights(CAVE, () -> DisplayLists.call(list)));
        } finally {
            DisplayLists.setBake(true);
            DisplayLists.delete(list, 1);
        }
    }
}
