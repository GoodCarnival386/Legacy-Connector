package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The GL state the old games posted RenderHandEvent and DrawBlockHighlightEvent in (1.7.10 and 1.12.2 alike). */
class EventStates1710Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    private static void inWorld(Runnable body) {
        RenderContext.beginWorld(new PoseStack(), type -> {
            throw new AssertionError("nothing is drawn");
        }, 0, OverlayTexture.NO_OVERLAY);
        try {
            body.run();
        } finally {
            RenderContext.end();
        }
    }

    @Test
    void aHandHandlerStartsUnlitWithoutLightmapAndFog() {
        inWorld(() -> {
            RenderContext.startHandEvent();
            assertFalse(RenderContext.isLightingEnabled());
            assertEquals(LightTexture.FULL_BRIGHT, RenderContext.vertexLight()); // the frame's light is 0: the lightmap is off
            assertFalse(GL11.glIsEnabled(2912));
            assertTrue(GL11.glIsEnabled(3008));
            assertTrue(RenderContext.cull());
        });
    }

    @Test
    void aHighlightHandlerStartsWithoutAlphaTestAndCulled() {
        inWorld(() -> {
            RenderContext.startHighlightEvent();
            assertFalse(RenderContext.isLightingEnabled());
            assertFalse(GL11.glIsEnabled(3008));
            assertTrue(RenderContext.cull());
        });
    }
}
