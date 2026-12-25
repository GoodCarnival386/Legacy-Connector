package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

class BodyYawTest {
    /** 1.21.1's turn of a standing player, which starts at body yaw 0. */
    private static float settle(float yaw) {
        float body = 0.0F;
        for (int tick = 0; tick < 40; tick++) {
            float off = Mth.wrapDegrees(yaw - body);
            if (Math.abs(off) > 50.0F) body += off - Mth.sign(off) * 50.0F;
        }
        return body;
    }

    /** Soul Industries' War Machine: the shoulder gun turns by clamp(yaw - bodyYaw, -22.5, 90). */
    @Test
    void theAngleToTheLookIsTheDifferenceOfTheFields() {
        assertEquals(310.0F, 200.0F - settle(200.0F), 0.01F, "1.21.1's own: the gun stands at its right stop");
        for (float yaw = -1000.0F; yaw <= 1000.0F; yaw += 12.5F) {
            float body = settle(yaw);
            float near = BodyYaw.near(body, yaw);
            assertEquals(Mth.wrapDegrees(yaw - body), yaw - near, 0.01F, "yaw " + yaw);
            assertEquals(0.0F, Mth.wrapDegrees(near - body), 0.01F, "the direction stays");
        }
    }

    @Test
    void aBodyInTheSameTurnIsLeftAsItIs() {
        assertEquals(12.345F, BodyYaw.near(12.345F, 60.0F));
        assertEquals(-179.0F, BodyYaw.near(-179.0F, -200.0F));
    }
}
