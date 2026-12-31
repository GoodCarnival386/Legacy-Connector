package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.12.2's GL state per particle layer: never lit; the lit layer entered with blending off and the additive function. */
class ParticleLayer1122Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    private static String state() {
        return (RenderContext.isLightingEnabled() ? "lit" : "unlit") + (RenderContext.blendEnabled() ? " blend " : " solid ") + RenderContext.blendDst();
    }

    @Test
    void theLitLayerStartsUnlitAndWithoutBlending() {
        List<String> seen = new ArrayList<>();
        RenderContext.beginWorld(new PoseStack(), type -> {
            throw new AssertionError("nothing is drawn");
        }, 0, OverlayTexture.NO_OVERLAY, RenderContext.KIND_PARTICLES);
        try {
            RenderContext.setBlend(true);
            boolean lit = LegacyParticles1122.layerState(0, false);
            seen.add(state());
            lit = LegacyParticles1122.layerState(3, lit);
            seen.add(state());
            RenderContext.setBlend(true); // a lit particle's own glEnable(GL_BLEND) lasts into the next one
            lit = LegacyParticles1122.layerState(3, lit);
            seen.add(state());
            LegacyParticles1122.layerState(1, lit);
            seen.add(state());
        } finally {
            RenderContext.end();
        }
        assertEquals(List.of("unlit blend 771", "unlit solid 1", "unlit blend 1", "unlit blend 771"), seen);
    }
}
