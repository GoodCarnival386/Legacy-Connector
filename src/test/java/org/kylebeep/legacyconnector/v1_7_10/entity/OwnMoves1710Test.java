package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnMoves1710;

/** Every push, step and current reaches a mod's entity through its own {@code moveEntity}; the game asked it, not only the mod itself. */
class OwnMoves1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
    }

    @Test
    void nothingMovesAFixedMob() throws ReflectiveOperationException {
        var host = HostedMob1710.host(HostedMob1710.of(OwnMoves1710.Fixed.class));
        host.noPhysics = true;
        double x = host.getX();
        host.move(MoverType.PISTON, new Vec3(1, 0, 0));
        assertEquals(x, host.getX());
    }

    @Test
    void theModsMethodRunsOnceForTheGameAndForTheMod() throws ReflectiveOperationException {
        var slow = HostedMob1710.of(OwnMoves1710.Slow.class);
        var host = HostedMob1710.host(slow);
        host.noPhysics = true;
        double x = host.getX();
        host.move(MoverType.SELF, new Vec3(1, 0, 0));
        assertEquals(x + 0.5, host.getX(), 1.0E-6);
        assertEquals(1, slow.asked);
        slow.moveEntity(1.0D, 0.0D, 0.0D);
        assertEquals(x + 1.0, host.getX(), 1.0E-6);
        assertEquals(2, slow.asked);
        host.move(MoverType.SELF, new Vec3(1, 0, 0));
        assertEquals(3, slow.asked, "the guard of the mod's own call ended with it");
    }

    @Test
    void theMobTicksItsEffects() throws ReflectiveOperationException {
        var statue = HostedMob1710.of(OwnMoves1710.Statue.class);
        HostedMob1710.host(statue).tickEffects();
        assertEquals(1, statue.asked);
    }
}
