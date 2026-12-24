package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The time of lying down in a mod's bed: by night, unless the version's mods say otherwise. */
class HostedBedsTest {
    @AfterEach
    void nobodySaysAnything() {
        HostedBeds.askTime((player, pos, bed) -> null);
    }

    private static boolean isTime(boolean day) {
        return HostedBeds.isTime(null, BlockPos.ZERO, null, day);
    }

    @Test
    void byNightUnlessAModSaysOtherwise() {
        HostedBeds.askTime((player, pos, bed) -> null);
        assertTrue(isTime(false));
        assertFalse(isTime(true));
        HostedBeds.askTime((player, pos, bed) -> true);
        assertTrue(isTime(true));
        HostedBeds.askTime((player, pos, bed) -> false);
        assertFalse(isTime(false));
    }

    @Test
    void oneVersionsMonsterIsEnough() {
        assertFalse(HostedBeds.hostedKeepsAwake(null, null));
        HostedBeds.askMobs((mob, player) -> false);
        assertFalse(HostedBeds.hostedKeepsAwake(null, null));
        HostedBeds.askMobs((mob, player) -> mob == null);
        assertTrue(HostedBeds.hostedKeepsAwake(null, null));
    }
}
