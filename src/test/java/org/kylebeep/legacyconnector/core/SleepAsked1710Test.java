package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** sleepInBedAt of 1.7.10 and trySleep of 1.12.2 kept their rules where no bed stands too (a sleeping bag). */
class SleepAsked1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void onlyAModsOwnCallAsksTheOldRulesWithoutABed() {
        var ground = Blocks.STONE.defaultBlockState();
        var bed = Blocks.RED_BED.defaultBlockState(); // the game goes through its own rules there
        assertFalse(HostedBeds.oldRules(false, ground));
        assertTrue(HostedBeds.asked(() -> HostedBeds.oldRules(false, ground)));
        assertFalse(HostedBeds.asked(() -> HostedBeds.oldRules(false, bed)));
        assertTrue(HostedBeds.oldRules(true, ground));
        assertTrue(HostedBeds.asked(() -> {
            HostedBeds.asked(() -> true);
            return HostedBeds.oldRules(false, ground);
        }));
        assertFalse(HostedBeds.oldRules(false, ground));
    }
}
