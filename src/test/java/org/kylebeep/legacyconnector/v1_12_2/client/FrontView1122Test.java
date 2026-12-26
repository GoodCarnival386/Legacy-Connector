package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** A name tag turned by RenderManager's angles, as the game and mods turn it, faces the camera behind the player and the one in front of him. */
class FrontView1122Test {
    @Test
    void theTagFacesTheCamera() {
        for (boolean front : new boolean[] {false, true}) {
            float yaw = 30.0F, pitch = 20.0F;
            // Camera.setup: the front view turns both angles
            float cameraYaw = front ? yaw + 180.0F : yaw, cameraPitch = front ? -pitch : pitch;
            float viewY = cameraYaw, viewX = LegacyEntityRenderer1122.viewPitch(cameraPitch, front);
            assertEquals(pitch, viewX, 1e-4F, "1.12.2's playerViewX is the player's own pitch");
            // EntityRenderer.drawNameplate
            var tag = new Quaternionf().rotateY((float) Math.toRadians(-viewY)).rotateX((float) Math.toRadians((front ? -1 : 1) * viewX));
            // towards the viewer in the tag's own space is -z before the scale by -0.025
            var towards = tag.transform(new Vector3f(0.0F, 0.0F, -1.0F));
            double y = Math.toRadians(cameraYaw), x = Math.toRadians(cameraPitch);
            var back = new Vector3f((float) (Math.sin(y) * Math.cos(x)), (float) Math.sin(x), (float) (-Math.cos(y) * Math.cos(x)));
            assertEquals(1.0F, towards.dot(back), 1e-4F, front ? "front" : "behind");
        }
    }
}
