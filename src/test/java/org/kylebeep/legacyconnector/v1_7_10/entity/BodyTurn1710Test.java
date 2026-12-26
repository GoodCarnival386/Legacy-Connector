package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnBody1710;

/** The body of a mob on the task AI follows its body helper, not the easing of players and old mobs. */
class BodyTurn1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aStandingMobsBodyFollowsItsHead() throws ReflectiveOperationException {
        var host = HostedMob1710.host(HostedMob1710.of(OwnBody1710.class));
        host.yBodyRot = 0.0F;
        host.yHeadRot = 100.0F;
        assertEquals(1.0F, host.tickHeadTurn(180.0F, 1.0F), "never walks backwards");
        assertEquals(25.0F, host.yBodyRot, "at most 75 degrees off the head");
    }
}
