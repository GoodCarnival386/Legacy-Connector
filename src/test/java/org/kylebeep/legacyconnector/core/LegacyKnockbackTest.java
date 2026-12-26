package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Blows push hosted mobs as {@code EntityLivingBase.knockBack} did. */
class LegacyKnockbackTest {
    @Test
    void resistanceIsAChanceAndNotAWeakerPush() {
        assertTrue(LegacyKnockback.stands(0.49D, 0.5D));
        assertFalse(LegacyKnockback.stands(0.5D, 0.5D));
        assertFalse(LegacyKnockback.stands(0.0D, 0.0D));
        assertTrue(LegacyKnockback.stands(0.999D, 1.0D));
    }

    @Test
    void aBlowHalvesTheMotionAndPushesAwayFromItsSource() {
        Vec3 pushed = LegacyKnockback.knocked(new Vec3(0.2D, 0.0D, -0.1D), 0.4D, 3.0D, 4.0D, true);
        assertEquals(0.1D - 0.24D, pushed.x, 1.0E-9D);
        assertEquals(0.4D, pushed.y, 1.0E-9D);
        assertEquals(-0.05D - 0.32D, pushed.z, 1.0E-9D);
    }

    @Test
    void aFallingMobIsLiftedOnlyUpTo189() {
        Vec3 falling = new Vec3(0.0D, -0.6D, 0.0D);
        assertEquals(0.1D, LegacyKnockback.knocked(falling, 0.4D, 1.0D, 0.0D, true).y, 1.0E-9D);
        assertEquals(-0.6D, LegacyKnockback.knocked(falling, 0.4D, 1.0D, 0.0D, false).y, 1.0E-9D);
    }

    @Test
    void aSprintersPushIsAddedToTheMotion() {
        Vec3 pushed = LegacyKnockback.shoved(new Vec3(-0.4D, 0.4D, 0.0D), 0.5D, 1.0D, 0.0D);
        assertEquals(-0.9D, pushed.x, 1.0E-9D);
        assertEquals(0.5D, pushed.y, 1.0E-9D);
    }

    @Test
    void everyHostOfOldMobsUsesIt() throws Exception {
        for (String host : new String[] {"v1_7_10/entity/LegacyMobHost", "v1_12_2/entity/MobHost1122", "vb1_7_3/LegacyB173Animal"}) {
            String source = Files.readString(Path.of("src/main/java/org/kylebeep/legacyconnector", host + ".java"));
            assertTrue(source.contains("LegacyKnockback.knock(this"), host);
        }
    }
}
