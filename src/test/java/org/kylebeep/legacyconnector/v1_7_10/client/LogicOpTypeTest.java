package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Text boxes of mods mark the selected text by inverting it (GL_COLOR_LOGIC_OP, GL_OR_REVERSE): the type of the draw has to carry it, or the mark hid the text. */
class LogicOpTypeTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static String typeOf(Runnable state) {
        String[] name = {""};
        RenderContext.beginWorld(new PoseStack(), type -> {
            name[0] = type.toString();
            return new RawGeometryCullTest.Counter(new java.util.TreeMap<>(), "");
        }, 0, OverlayTexture.NO_OVERLAY);
        try {
            state.run();
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex3f(0, 0, 0);
            GL11.glVertex3f(1, 0, 0);
            GL11.glVertex3f(1, 1, 0);
            GL11.glVertex3f(0, 1, 0);
            GL11.glEnd();
        } finally {
            RenderContext.end();
        }
        return name[0];
    }

    @Test
    void theDrawCarriesTheOperation() {
        assertFalse(typeOf(() -> {}).contains("legacy_logic"));
        String type = typeOf(() -> {
            RenderContext.setTexture2d(false);
            RenderContext.setLogic(true);
            RenderContext.setLogicOp(5387);
            assertTrue(GL11.glIsEnabled(3058));
        });
        assertTrue(type.contains("legacy_logic_5387"), type);
        assertFalse(typeOf(() -> {}).contains("legacy_logic"), "a frame starts without it");
    }

    @Test
    void theAttributeStackPutsTheOperationBack() {
        String type = typeOf(() -> {
            RenderContext.setLogicOp(5382);
            RenderContext.setLogic(true);
            RenderContext.pushAttrib(0x4000 /* GL_COLOR_BUFFER_BIT */);
            RenderContext.setLogicOp(5387);
            RenderContext.popAttrib();
        });
        assertTrue(type.contains("legacy_logic_5382"), type);
    }
}
