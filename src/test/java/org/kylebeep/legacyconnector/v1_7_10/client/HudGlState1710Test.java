package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.gui.GuiGraphics;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** GuiIngameForge posted most HUD events with blending on: a handler that draws a half-transparent texture switches nothing on itself. */
class HudGlState1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Overlay {
        final List<String> seen = new ArrayList<>();

        @SubscribeEvent
        public void pre(RenderGameOverlayEvent.Pre event) {
            note(event);
        }

        @SubscribeEvent
        public void post(RenderGameOverlayEvent.Post event) {
            note(event);
        }

        private void note(RenderGameOverlayEvent event) {
            seen.add(event.type + " " + RenderContext.blendEnabled());
        }
    }

    @Test
    void handlersFindTheBlendingGuiIngameForgeLeft() throws Exception {
        var gui = Allocated.of(GuiGraphics.class);
        Allocated.set(gui, GuiGraphics.class, "pose", new PoseStack());
        var post = HudEvents1710.class.getDeclaredMethod("post", GuiGraphics.class, RenderGameOverlayEvent.class);
        post.setAccessible(true);
        var root = new RenderGameOverlayEvent(0, null, 0, 0);
        var overlay = new Overlay();
        MinecraftForge.EVENT_BUS.register(overlay);
        try {
            post.invoke(null, gui, new RenderGameOverlayEvent.Text(root, new ArrayList<>(), new ArrayList<>()));
            post.invoke(null, gui, new RenderGameOverlayEvent.Post(root, ElementType.HOTBAR));
            post.invoke(null, gui, new RenderGameOverlayEvent.Post(root, ElementType.ALL));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(overlay);
        }
        assertEquals(List.of("TEXT true", "HOTBAR false", "ALL true"), overlay.seen);
    }
}
