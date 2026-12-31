package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderLivingEvent;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.client.CarriedPoses;

/** What a 1.12.2 handler of {@code RenderLivingEvent.Pre} left on the matrix ends with its draw, also when a later listener cancels it. */
class LivingCanceledLater1122Test {
    public static class Raises {
        @SubscribeEvent
        public void before(RenderLivingEvent.Pre<?> e) {
            GlStateManager.translate(0.0D, 0.5D, 0.0D);
        }
    }

    /** A player renderer that leaves the pose at the entity, as for a player who stands. */
    private static final class Standing extends PlayerRenderer {
        private Standing() {
            super(null, false);
        }

        @Override
        public Vec3 getRenderOffset(AbstractClientPlayer entity, float partialTicks) {
            return Vec3.ZERO;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aDrawCanceledByALaterListenerLeavesNothing() throws Exception {
        drawn(false);
    }

    @Test
    void aDrawnMobIsRaisedUntilPost() throws Exception {
        drawn(true);
    }

    private static void drawn(boolean post) throws Exception {
        var handler = new Raises();
        MinecraftForge.EVENT_BUS.register(handler);
        try (var drawn = new DrawnPlayer1122()) {
            var renderer = Allocated.of(Standing.class);
            PoseStack pose = DrawnPlayer1122.dispatched(0);
            // as the mixin has it: every living entity's draw is opened and closed around the renderer's method
            Object draw = CarriedPoses.open(pose);
            DrawnPlayer1122.hear("onLivingPre", new net.neoforged.neoforge.client.event.RenderLivingEvent.Pre<>(drawn.player, renderer, 1, pose, null, 0));
            assertEquals(DrawnPlayer1122.Y + 0.5, pose.last().pose().transformPosition(new Vector3f()).y, 1e-4, "raised");
            if (post) {
                DrawnPlayer1122.hear("onLivingPost", new net.neoforged.neoforge.client.event.RenderLivingEvent.Post<>(drawn.player, renderer, 1, pose, null, 0));
                assertEquals(DrawnPlayer1122.Y, pose.last().pose().transformPosition(new Vector3f()).y, 1e-4, "Post ends it");
            }
            CarriedPoses.close(draw);
            pose.popPose(); // the dispatcher's
            assertTrue(pose.clear(), "the stack is left as the frame began: \"Pose stack not empty\"");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(handler);
        }
    }
}
