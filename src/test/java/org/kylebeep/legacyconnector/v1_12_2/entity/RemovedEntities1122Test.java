package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's {@code setDead()} when the modern game takes its entity away. */
class RemovedEntities1122Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
    }

    public static class Mortal extends Entity {
        int dead;

        public Mortal() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public void setDead() {
            dead++;
        }
    }

    @Test
    void theClientTellsIt() throws ReflectiveOperationException {
        var host = Allocated.of(EntityHost1122.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, EntityHost1122.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }

    @Test
    void theClientTellsAnItem() throws ReflectiveOperationException {
        var host = Allocated.of(ItemHost1122.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, ItemHost1122.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }

    @Test
    void theClientTellsAProjectile() throws ReflectiveOperationException {
        var host = Allocated.of(ProjectileHost1122.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, ProjectileHost1122.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }

    @Test
    void theClientTellsAMob() throws ReflectiveOperationException {
        var host = Allocated.of(MobHost1122.class);
        var legacy = Allocated.of(Mortal.class);
        Allocated.set(host, MobHost1122.class, "legacy", legacy);
        host.onClientRemoval();
        assertEquals(1, legacy.dead);
    }

    /** The original's onKillCommand is nothing but setDead(): a mod's fishing hook lets go of its angler there. */
    @Test
    void killRunsIt() throws ReflectiveOperationException {
        var plain = Allocated.of(EntityHost1122.class);
        var thrown = Allocated.of(ProjectileHost1122.class);
        var item = Allocated.of(ItemHost1122.class);
        var first = Allocated.of(Mortal.class);
        var second = Allocated.of(Mortal.class);
        var third = Allocated.of(Mortal.class);
        Allocated.set(plain, EntityHost1122.class, "legacy", first);
        Allocated.set(thrown, ProjectileHost1122.class, "legacy", second);
        Allocated.set(item, ItemHost1122.class, "legacy", third);
        plain.kill();
        thrown.kill();
        item.kill();
        assertEquals(1, first.dead);
        assertEquals(1, second.dead);
        assertEquals(1, third.dead);
    }
}
