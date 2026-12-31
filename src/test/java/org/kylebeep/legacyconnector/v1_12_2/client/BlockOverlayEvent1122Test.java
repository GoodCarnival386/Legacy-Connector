package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** The GL state the old games posted RenderBlockOverlayEvent in (fire, water, a block at the eyes). */
class BlockOverlayEvent1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theHandlerStartsUnlitWithoutAlphaTestAndFogAndCulled() {
        ClientEvents1122.beginBlockOverlay(new PoseStack(), type -> {
            throw new AssertionError("nothing is drawn");
        });
        try {
            assertFalse(RenderContext.isLightingEnabled(), "lighting off");
            assertFalse(GL11.glIsEnabled(3008), "alpha test off");
            assertFalse(GL11.glIsEnabled(2912), "fog off");
            assertFalse(RenderContext.blendEnabled(), "blending off");
            assertTrue(RenderContext.cull(), "culling on");
        } finally {
            RenderContext.end();
        }
    }
}
