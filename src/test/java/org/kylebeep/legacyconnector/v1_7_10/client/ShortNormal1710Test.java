package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The short normal of arrow-like renderers under GL_RESCALE_NORMAL: such a draw took the ambient light only (IC2 Classic's laser, #233). */
class ShortNormal1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach
    void reset() {
        RenderContext.resetState();
        RenderContext.st().noOwnNormal = false;
    }

    private static org.joml.Vector3f lit() {
        RenderContext.State s = RenderContext.st();
        s.noOwnNormal = true;
        PoseStack pose = new PoseStack();
        pose.scale(0.05625F, 0.05625F, 0.05625F);
        return RenderContext.shortNormal(s, pose.last());
    }

    @Test
    void anArrowsNormalStaysShort() {
        RenderContext.setRescaleNormal(true);
        RenderContext.currentNormal(0.0F, 0.0F, 0.05625F);
        assertEquals(0.05625F, lit().length(), 1.0E-4F);
        RenderContext.setRescaleNormal(false);
        assertNull(lit(), "over with the arrow");
    }

    @Test
    void othersAreLitByTheirFaces() {
        RenderContext.currentNormal(0.0F, 0.0F, 0.05625F);
        assertNull(lit(), "without rescaling the scale made it a whole one");
        RenderContext.setRescaleNormal(true);
        RenderContext.currentNormal(0.0F, 1.0F, 0.0F);
        assertNull(lit());
        RenderContext.currentNormal(0.0F, 0.0F, 0.05625F);
        lit();
        RenderContext.st().noOwnNormal = false;
        assertNull(RenderContext.shortNormal(RenderContext.st(), new PoseStack().last()), "a draw that brings its normals");
    }
}
