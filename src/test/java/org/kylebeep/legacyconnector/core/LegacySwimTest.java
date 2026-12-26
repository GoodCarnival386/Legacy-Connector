package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
            assertTrue(source.contains("LegacySwim.sunk(this, motion.y"), host);
        }
        assertTrue(Files.readString(Path.of("src/main/java/org/kylebeep/legacyconnector/core/LegacySwim.java")).contains("wet(mob.yo,"), "the height before the move");
    }

    @Test
    void theSwimmingTaskAsksTheOldQuestionToo() throws Exception {
        for (String shim : new String[] {"v1_7_10", "v1_12_2"}) {
            String source = Files.readString(Path.of("src/main/java/legacyconnector", shim, "net/minecraft/entity/ai/EntityAISwimming.java"));
            assertTrue(source.contains("LegacyFloatGoal::new"), shim);
        }
    }

    /** Seen on the original 1.12.2 server (original-mobs-forge1122): a soldier in water eight blocks deep floats at 7.19 on average, not at 7.43. */
    @Test
    void aFloatingMobKeepsFourTenthsOfItsBoxInTheWater() {
        double surface = 8.0D - 1.0D / 9.0D;
        assertTrue(LegacySwim.wet(7.59D, surface - 7.59D));
        assertFalse(LegacySwim.wet(7.61D, surface - 7.61D));
        assertTrue(LegacySwim.wet(0.0D, 0.2D), "a whole block of water counts, however low its surface");
        var random = new java.util.Random(1);
        double y = 0.2D, motion = 0.0D, sum = 0.0D;
        for (int tick = 0; tick < 4200; tick++) {
            boolean inWater = y < surface;
            boolean wet = inWater && LegacySwim.wet(y, surface - y);
            if (wet && random.nextFloat() < 0.8F) motion = LegacySwim.risen(motion, 1.0D);
            y += motion;
            motion = !inWater ? (motion - 0.08D) * 0.98D
                    : wet ? LegacySwim.sunk(motion * 0.8D, 0.08D) : LegacySwim.fallen(motion * 0.8D, 0.08D);
            if (tick >= 200) sum += y;
        }
        assertEquals(7.29D, sum / 4000.0D, 0.1D);
    }
}
