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
}
