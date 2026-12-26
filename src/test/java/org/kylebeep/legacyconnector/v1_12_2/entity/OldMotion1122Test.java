package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Monsters1122;

/** How a hosted mob moves and is moved, by the numbers in 1.12.2's bytecode ({@code tools/dev/mob-rules-audit.tsv}). */
class OldMotion1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theModsSpeedInTheAirReachesTheGame() throws ReflectiveOperationException {
        var mob = HostedMob1122.of(Monsters1122.Plain.class);
        assertEquals(0.02F, HostedMob1122.host(mob).getFlyingSpeed());
        EntityLivingBase.mcc$set$jumpMovementFactor(mob, 0.1F);
        assertEquals(0.1F, HostedMob1122.host(mob).getFlyingSpeed());
    }
}
