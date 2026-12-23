package org.kylepitcock.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.Allocated;
import testmod1710.Despawners1710;

/** Which of 1.7.10's mobs go when no player is near, for the mods' mobs that extend them. */
class CanDespawn1710Test {
    @BeforeAll
    static void boot() {
        org.kylepitcock.legacyconnector.GameForTests.boot();
    }

    @Test
    void golemsAndVillagersStay() throws ReflectiveOperationException {
        assertFalse(Allocated.of(Despawners1710.Golem.class).mcc$canDespawn());
        assertFalse(Allocated.of(Despawners1710.Villager.class).mcc$canDespawn());
    }

    @Test
    void aZombieStaysWhileItIsCured() throws ReflectiveOperationException {
        var zombie = Allocated.of(Despawners1710.Zombie.class);
        assertTrue(zombie.mcc$canDespawn());
        zombie.cured = true;
        assertFalse(zombie.mcc$canDespawn());
    }

    @Test
    void wolvesAndOcelotsGoWhenWildAndTwoMinutesOld() throws ReflectiveOperationException {
        var wolf = Allocated.of(Despawners1710.Wolf.class);
        var ocelot = Allocated.of(Despawners1710.Ocelot.class);
        for (int age : new int[] {2400, 2401}) {
            Entity.mcc$set$ticksExisted(wolf, age);
            Entity.mcc$set$ticksExisted(ocelot, age);
            assertEquals(age > 2400, wolf.mcc$canDespawn());
            assertEquals(age > 2400, ocelot.mcc$canDespawn());
        }
        wolf.tamed = ocelot.tamed = true;
        assertFalse(wolf.mcc$canDespawn());
        assertFalse(ocelot.mcc$canDespawn());
    }

    @Test
    void aChickenGoesOnlyAsAJockeysMount() throws ReflectiveOperationException {
        var chicken = Allocated.of(Despawners1710.Chicken.class);
        assertFalse(chicken.mcc$canDespawn());
        chicken.func_152117_i(true);
        assertTrue(chicken.mcc$canDespawn());
    }

    @Test
    void theSameIn1122() throws ReflectiveOperationException {
        var chicken = Allocated.of(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityChicken.class);
        assertFalse(chicken.mcc$canDespawn());
        chicken.setChickenJockey(true);
        assertTrue(chicken.mcc$canDespawn());
    }
}
