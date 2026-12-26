package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnBody1122;

/** A mob's body turns through its own helper, and through the game's when it calls that. */
class BodyTurn1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void aModsHelperIsAsked() throws ReflectiveOperationException {
        var mob = HostedMob1122.of(OwnBody1122.Statue.class);
        var host = HostedMob1122.host(mob);
        host.yBodyRot = 30.0F;
        host.yHeadRot = 170.0F;
        assertEquals(1.0F, host.tickHeadTurn(90.0F, 1.0F));
        assertEquals(1, mob.asked);
        assertEquals(30.0F, host.yBodyRot, "its body stays as it is");
    }

    @Test
    void aStandingMobsBodyFollowsItsHead() throws ReflectiveOperationException {
        var host = HostedMob1122.host(HostedMob1122.of(OwnBody1122.Follower.class));
        host.yBodyRot = 0.0F;
        host.yHeadRot = 100.0F;
        assertEquals(1.0F, host.tickHeadTurn(180.0F, 1.0F), "never walks backwards");
        assertEquals(25.0F, host.yBodyRot, "at most 75 degrees off the head");
    }
}
