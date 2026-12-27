package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's {@code setDead()} when the modern game takes its entity away. */
class RemovedEntities1710Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
    }

    public static class Mortal extends Entity {
        int dead;

        public Mortal() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public void setDead() {
            dead++;
        }
    }

    @Test
    void theClientTellsIt() throws ReflectiveOperationException {
        var host = Allocated.of(LegacyEntityHost.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, LegacyEntityHost.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }

    @Test
    void theClientTellsAnItem() throws ReflectiveOperationException {
        var host = Allocated.of(LegacyItemHost.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, LegacyItemHost.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }

    @Test
    void theClientTellsAProjectile() throws ReflectiveOperationException {
        var host = Allocated.of(LegacyProjectileHost.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, LegacyProjectileHost.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }

    @Test
    void theClientTellsAMob() throws ReflectiveOperationException {
        var host = Allocated.of(LegacyMobHost.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, LegacyMobHost.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }
}
