package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** A mob's way up in a liquid is 1.12.2's and older. */
class LegacySwimTest {
    @Test
    void aMobThatDivesByItselfGoesDownWhileItsSwimmingTaskJumps() {
        // the thrall of The Depths of Madness (#741): motionY = -0.07 each tick, then the jump of the swimming task, then its own travel (move, half the speed)
        double y = 168.0D;
        for (int tick = 0; tick < 100; tick++) {
            double motion = -0.07D;
            if (tick % 5 != 0) motion = LegacySwim.risen(motion, 1.0D);
            y += motion;
        }
        assertEquals(164.2D, y, 0.01D);
    }

    @Test
    void theSwimSpeedOfModernModsCounts() {
        assertEquals(0.08D, LegacySwim.risen(0.0D, 2.0D), 1.0E-6D);
    }

    @Test
    void aMobSinksInWaterAtTheOldSpeed() {
        double motion = 0.0D;
        for (int tick = 0; tick < 100; tick++) motion = LegacySwim.sunk(motion * 0.8D, 0.08D);
        assertEquals(-0.1D, motion, 1.0E-6D);
        assertEquals(0.05D, LegacySwim.sunk(0.05D, 0.0D), 0.0D);
    }

    @Test
    void everyHostOfOldMobsUsesIt() throws Exception {
        for (String host : new String[] {"v1_7_10/entity/LegacyMobHost", "v1_12_2/entity/MobHost1122", "vb1_7_3/LegacyB173Animal"}) {
            String source = Files.readString(Path.of("src/main/java/org/kylebeep/legacyconnector", host + ".java"));
            assertTrue(source.contains("LegacySwim.rise(this"), host);
            assertTrue(source.contains("LegacySwim.sunk(motion.y"), host);
        }
    }
}
