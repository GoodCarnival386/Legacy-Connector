package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_7_10.net.minecraft.client.particle.EffectRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.particle.EntityFX;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** GL lighting while particles draw: off for the layers of renderParticles, on for the lit layer, as 1.7.10's EntityRenderer had it (#103: dim flames). */
class ParticleLightingTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Notes the state it is drawn in. */
    private static final class Probe extends EntityFX {
        private final int layer;
        private final Map<Integer, Boolean> seen;

        Probe(int layer, Map<Integer, Boolean> seen) {
            super(null, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);
            this.layer = layer;
            this.seen = seen;
        }

        @Override
        public int getFXLayer() {
            return layer;
        }

        @Override
        public int getBrightnessForRender(float partialTicks) {
            return 0xF000F0;
        }

        @Override
        public void renderParticle(Tessellator t, float partialTicks, float rx, float rxz, float rz, float ryz, float rxy) {
            seen.put(layer, RenderContext.isLightingEnabled());
        }
    }

    @Test
    void onlyTheLitLayerHasLighting() {
        Map<Integer, Boolean> seen = new TreeMap<>();
        EffectRenderer effects = new EffectRenderer(null, null);
        for (int layer = 0; layer < 4; layer++) effects.addEffect(new Probe(layer, seen));
        RenderContext.beginWorld(new PoseStack(), type -> {
            throw new AssertionError("nothing is drawn");
        }, 0, OverlayTexture.NO_OVERLAY, RenderContext.KIND_PARTICLES);
        try {
            effects.mcc$render(0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F);
        } finally {
            RenderContext.end();
        }
        assertEquals(Map.of(0, false, 1, false, 2, false, 3, true), seen);
    }
}
