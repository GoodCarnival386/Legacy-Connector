package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.GameForTests;
import testmod1122.HostHooks1122;
import testmod1122.OwnHooks;

/** Methods of a 1.12.2 mob that nothing asked: the host asks them when the mod declares them, and keeps the game's answer when it does not. */
class MobHookForwards1122Test {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        GameForTests.boot();
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        unsafe = (sun.misc.Unsafe) field.get(null);
    }

    @Test
    void theHostAsksTheModsMethods() throws ReflectiveOperationException {
        var ghost = (HostHooks1122.Ghost) unsafe.allocateInstance(HostHooks1122.Ghost.class);
        var host = (MobHost1122) unsafe.allocateInstance(MobHost1122.class);
        unsafe.putObject(host, unsafe.objectFieldOffset(MobHost1122.class.getDeclaredField("legacy")), ghost);
        assertTrue(host.displayFireAnimation());
        assertEquals(77, host.getMaxFallDistance());
        assertEquals(false, HostForwards1122.inWater(ghost));
        host.setLastHurtByMob(null);
        assertEquals(1, ghost.attackers);
        assertNull(host.getLastHurtByMob());
    }

    @Test
    void aModThatSaysNothingKeepsTheGamesAnswers() throws ReflectiveOperationException {
        var plain = (OwnHooks.SoftMob) unsafe.allocateInstance(OwnHooks.SoftMob.class);
        assertNull(HostForwards1122.rendersOnFire(plain));
        assertNull(HostForwards1122.splashSound(plain));
        assertNull(HostForwards1122.inWater(plain));
        assertNull(HostForwards1122.maxFall(plain));
        assertFalse(HostForwards1122.revenge(plain, null));
    }
}
