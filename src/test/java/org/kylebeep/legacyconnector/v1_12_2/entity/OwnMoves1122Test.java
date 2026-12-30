package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnMoves1122;

/** Every push, step and current reaches a mod's entity through its own {@code move}; the game asked it, not only the mod itself. */
class OwnMoves1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void nothingMovesAFixedMob() throws ReflectiveOperationException {
        var host = HostedMob1122.host(HostedMob1122.of(OwnMoves1122.Fixed.class));
        host.noPhysics = true;
        double x = host.getX();
        host.move(MoverType.PISTON, new Vec3(1, 0, 0));
        assertEquals(x, host.getX());
    }

    @Test
    void theModsMethodRunsOnceForTheGameAndForTheMod() throws ReflectiveOperationException {
        var slow = HostedMob1122.of(OwnMoves1122.Slow.class);
        var host = HostedMob1122.host(slow);
        host.noPhysics = true;
        double x = host.getX();
        host.move(MoverType.SELF, new Vec3(1, 0, 0));
        assertEquals(x + 0.5, host.getX(), 1.0E-6);
        assertEquals(1, slow.asked);
        slow.move(legacyconnector.v1_12_2.net.minecraft.entity.MoverType.SELF, 1.0D, 0.0D, 0.0D);
        assertEquals(x + 1.0, host.getX(), 1.0E-6);
        assertEquals(2, slow.asked);
        host.move(MoverType.SELF, new Vec3(1, 0, 0));
        assertEquals(3, slow.asked, "the guard of the mod's own call ended with it");
    }

    @Test
    void theMobGlowsRaisesNoDustAndHearsOfItsMeal() throws ReflectiveOperationException {
        var eater = HostedMob1122.of(OwnMoves1122.Eater.class);
        var host = HostedMob1122.host(eater);
        assertFalse(host.isCurrentlyGlowing(), "the outline is the client's");
        Allocated.set(host.level(), net.minecraft.world.level.Level.class, "isClientSide", true);
        assertTrue(host.isCurrentlyGlowing());
        host.spawnSprintParticle();
        assertEquals(1, eater.dust);
        host.completeUsingItem();
        assertEquals(1, eater.meals, "its super call ends the meal and does not come back");
    }
}
