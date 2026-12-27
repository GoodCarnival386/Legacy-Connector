package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.EntityRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import testmod1710.ArmRenderer;

/** The first person arm of a mod's own player renderer, and the hand a mod draws itself from RenderHandEvent. */
class OwnArm1710Test {
    @Test
    void onlyARendererWithAnArmOfItsOwnTakesTheArm() throws Exception {
        assertTrue(ClientEvents1710.ownArm(Allocated.of(ArmRenderer.class)));
        assertFalse(ClientEvents1710.ownArm(Allocated.of(ArmRenderer.Plain.class)));
        assertFalse(ClientEvents1710.ownArm(Allocated.of(RenderPlayer.class)));
    }

    @Test
    void theHandStartsFromTheEventsMatrixWhateverTheCallerDid() {
        PoseStack event = new PoseStack();
        event.translate(0, 2, 0);
        PoseStack now = new PoseStack();
        now.translate(0, 2, 0);
        now.pushPose();
        now.translate(7, 0, 0);
        ClientEvents1710.startAgain(now, event);
        assertEquals(0, now.last().pose().m30());
        assertEquals(2, now.last().pose().m31());
        now.popPose();
        assertEquals(2, now.last().pose().m31());
    }

    @Test
    void modsReachTheHand() throws Exception {
        assertNotNull(EntityRenderer.class.getMethod("renderHand", float.class, int.class));
    }
}
