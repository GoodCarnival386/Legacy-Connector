package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderLivingEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderPlayerEvent;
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
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * 1.12's RenderPlayerEvents have a sneaking player's own place; RenderPlayer then took 2/16 off it, and the RenderLivingEvents have that. A handler's
 * {@code translate(x, y, z)} arrives at the y it was given.
 */
class CrouchingPlayerEvents1122Test {
    /** The game's own move of a crouching player's pose. */
    private static final double SUNK = -0.125;

    private static final class Crouching extends PlayerRenderer {
        private Crouching() {
            super(null, false);
        }

        @Override
        public Vec3 getRenderOffset(AbstractClientPlayer entity, float partialTicks) {
            return new Vec3(0, SUNK, 0);
        }
    }

    public static class Handler {
        final List<String> heard = new ArrayList<>();

        private void place(String event, double x, double y, double z) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            Vector3f arrived = RenderContext.pose().last().pose().transformPosition(new Vector3f());
            GlStateManager.popMatrix();
            heard.add(event + " y " + (float) y + " at " + arrived.y);
        }

        @SubscribeEvent
        public void player(RenderPlayerEvent.Pre e) {
            place("player pre", e.getX(), e.getY(), e.getZ());
        }

        @SubscribeEvent
        public void player(RenderPlayerEvent.Post e) {
            place("player post", e.getX(), e.getY(), e.getZ());
        }

        @SubscribeEvent
        public void living(RenderLivingEvent.Pre<?> e) {
            place("living pre", e.getX(), e.getY(), e.getZ());
        }

        @SubscribeEvent
        public void living(RenderLivingEvent.Post<?> e) {
            place("living post", e.getX(), e.getY(), e.getZ());
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theLivingEventsHaveTheLoweredPlaceAndThePlayerEventsNot() throws Exception {
        var handler = new Handler();
        MinecraftForge.EVENT_BUS.register(handler);
        try (var drawn = new DrawnPlayer1122()) {
            var renderer = Allocated.of(Crouching.class);
            PoseStack pose = DrawnPlayer1122.dispatched(SUNK);
            Object draw = CarriedPoses.open(pose);
            DrawnPlayer1122.hear("onPlayerPre", new net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre(drawn.player, renderer, 1, pose, null, 0));
            DrawnPlayer1122.hear("onLivingPre", new net.neoforged.neoforge.client.event.RenderLivingEvent.Pre<>(drawn.player, renderer, 1, pose, null, 0));
            DrawnPlayer1122.hear("onLivingPost", new net.neoforged.neoforge.client.event.RenderLivingEvent.Post<>(drawn.player, renderer, 1, pose, null, 0));
            DrawnPlayer1122.hear("onPlayerPost", new net.neoforged.neoforge.client.event.RenderPlayerEvent.Post(drawn.player, renderer, 1, pose, null, 0));
            CarriedPoses.close(draw);
            assertEquals(List.of("player pre y 2.0 at 2.0", "living pre y 1.875 at 1.875", "living post y 1.875 at 1.875", "player post y 2.0 at 2.0"),
                    handler.heard);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(handler);
        }
    }
}
