package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.12's RenderItemFrame posted RenderItemInFrameEvent with lighting off and the block atlas bound. */
class ItemFrameEvent1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theHandlerStartsUnlitOnTheBlockAtlas() {
        ClientEvents1122.beginItemFrame(new PoseStack(), null, 0);
        try {
            assertFalse(RenderContext.isLightingEnabled(), "lighting off");
            assertEquals(TextureAtlas.LOCATION_BLOCKS, RenderContext.texture(), "the block atlas");
        } finally {
            RenderContext.end();
        }
    }
}
