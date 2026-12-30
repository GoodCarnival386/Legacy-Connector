package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Skulls1122;

/** A 1.12.2 mod's subclass of the wither skull: not burning, not to be hit back, and slower when blue. */
class WitherSkullKind1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void itNeitherBurnsNorTakesAHit() {
        var skull = new Skulls1122.Skull((World) null);
        assertFalse(skull.fiery(), "fiery");
        assertFalse(skull.isBurning(), "burning");
        assertFalse(skull.canBeCollidedWith(), "collidable");
        assertFalse(skull.attackEntityFrom(DamageSource.IN_FIRE, 4.0F));
    }

    @Test
    void theBlueOneIsSlowerAndTellsItsClient() {
        var skull = new Skulls1122.Skull((World) null);
        assertEquals(0.95F, skull.factor());
        skull.setInvulnerable(true);
        assertEquals(0.73F, skull.factor());
        assertTrue(skull.getDataManager().getAll().stream().anyMatch(e -> Boolean.TRUE.equals(e.getValue())), "in the synced data");
    }
}
