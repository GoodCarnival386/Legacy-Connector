package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.FarSeen1710;

/** 1.7.10 drew an entity up to 64 blocks times the average edge of its box times its own {@code renderDistanceWeight}. */
class DrawDistance1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.living();
    }

    /** Whether a mob is drawn at so many times the distance its box alone gives. */
    private static boolean drawn(Class<? extends Entity> type, double times) throws ReflectiveOperationException {
        var mob = HostedMob1710.of(type);
        double range = Entity.mcc$get$boundingBox(mob).getAverageEdgeLength() * 64.0D;
        assertTrue(range > 10.0D, "the mob has a box");
        return HostedMob1710.host(mob).shouldRenderAtSqrDistance(range * times * range * times);
    }

    @Test
    void theWeightStretchesTheDistance() throws ReflectiveOperationException {
        assertTrue(drawn(FarSeen1710.Far.class, 9.9D));
        assertFalse(drawn(FarSeen1710.Far.class, 10.1D));
    }

    @Test
    void theWeightShortensTheDistance() throws ReflectiveOperationException {
        assertTrue(drawn(FarSeen1710.Near.class, 0.24D));
        assertFalse(drawn(FarSeen1710.Near.class, 0.26D));
    }

    @Test
    void withoutAWeightItIsTheGamesOwn() throws ReflectiveOperationException {
        assertTrue(drawn(FarSeen1710.Plain.class, 0.99D));
        assertFalse(drawn(FarSeen1710.Plain.class, 1.01D));
    }
}
