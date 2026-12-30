package legacyconnector.v1_7_10.net.minecraft.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** 1.7.10's {@code setupCameraTransform} began every world pass with {@code farPlaneDistance = renderDistanceChunks * 16}. */
class FarPlane1710Test {
    @Test
    void theRendererInUseSeesAsFarAsTheGame() throws Exception {
        var renderer = Allocated.of(EntityRenderer.class);
        assertEquals(192.0F, EntityRenderer.mcc$farPlane(renderer, true, 12));
        EntityRenderer.mcc$set$farPlaneDistance(renderer, 5.0F);
        assertEquals(192.0F, EntityRenderer.mcc$farPlane(renderer, true, 12), "written again every pass");
        assertEquals(5.0F, EntityRenderer.mcc$farPlane(renderer, false, 12), "a renderer of a mod's own keeps what it was given");
    }

    /** The original wrote it on the renderer it was called on. */
    @Test
    void aRendererOfAModsOwnGetsItFromItsCameraSetup() throws Exception {
        try (var game = new org.kylebeep.legacyconnector.RunningGame()) {
            var own = Allocated.of(EntityRenderer.class);
            own.setupCameraTransform(0.0F, 0);
            int chunks = legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings.mcc$get$renderDistanceChunks(null);
            org.junit.jupiter.api.Assertions.assertTrue(chunks > 0);
            assertEquals(chunks * 16.0F, EntityRenderer.mcc$farPlane(own, false, 0));
        }
    }
}
