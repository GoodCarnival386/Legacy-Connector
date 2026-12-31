package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.RenderLivingEvent;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.renderer.MultiBufferSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.7.10 posted the living and player render events with GL_CULL_FACE on: a shield drawn there showed one side only. */
class RenderEventCull1710Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    public static final class Listener {
        final List<Boolean> culled = new ArrayList<>();

        @SubscribeEvent
        public void onPre(RenderLivingEvent.Pre e) {
            culled.add(RenderContext.cull());
        }
    }

    @Test
    void aLivingHandlerStartsWithCullingOn() throws Exception {
        var post = EventBridge1710.class.getDeclaredMethod("postInWorld", Event.class, PoseStack.class, MultiBufferSource.class, int.class,
                double[].class, double[].class);
        post.setAccessible(true);
        MultiBufferSource none = type -> {
            throw new AssertionError("nothing is drawn");
        };
        Listener listener = new Listener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            post.invoke(null, new RenderLivingEvent.Pre(null, null, 0, 0, 0), new PoseStack(), none, 0, new double[3], new double[3]);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        assertEquals(List.of(true), listener.culled);
    }
}
