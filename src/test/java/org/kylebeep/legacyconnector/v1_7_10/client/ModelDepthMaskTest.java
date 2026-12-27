package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Boxes drawn solid after an enchantment glint are drawn before the next glDepthMask(false): they waited over it as the glint may, and lost their depth. */
class ModelDepthMaskTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aSolidModelAfterAGlintDoesNotWaitOverTheDepthMask() {
        try (var bytes = new ByteBufferBuilder(4096)) {
            MultiBufferSource buffers = MultiBufferSource.immediate(bytes);
            RenderContext.beginWorld(new PoseStack(), buffers, 0, OverlayTexture.NO_OVERLAY);
            try {
                RenderContext.setCull(false);
                RenderContext.setBlend(true);
                RenderContext.setBlendFunc(768, 1);
                RenderContext.setDepthFunc(514);
                RenderContext.setDepthWrite(false);
                RenderContext.modelBuffer();
                assertTrue(RenderContext.st().carriesMasks, "the glint sets the mask itself");
                RenderContext.setBlend(false);
                RenderContext.setBlendFunc(770, 771);
                RenderContext.setDepthFunc(515);
                RenderContext.setDepthWrite(true);
                RenderContext.modelBuffer();
                assertFalse(RenderContext.st().carriesMasks, "the armor is drawn under the mask in force");
            } finally {
                RenderContext.resetState();
                RenderContext.end();
            }
        }
    }
}
