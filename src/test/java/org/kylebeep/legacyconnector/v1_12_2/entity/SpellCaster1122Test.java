package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.AbstractIllager.IllagerArmPose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Caster1122;

/** A spell warms up for 20 ticks while the task that holds the illager still runs beside it, and is cast. */
class SpellCaster1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theSpellIsCast() throws ReflectiveOperationException {
        var mob = HostedMob1122.in(Caster1122.class, BlocksLevel.of(Map.of()).withWorldData());
        for (int i = 0; i < 10; i++) mob.tick();
        assertFalse(mob.isSpellcasting(), "nobody to cast at");
        mob.target = mob;
        for (int i = 0; i < 15; i++) mob.tick();
        assertTrue(mob.isSpellcasting());
        assertEquals(IllagerArmPose.SPELLCASTING, mob.getArmPose());
        assertEquals(0, mob.cast);
        for (int i = 0; i < 20; i++) mob.tick();
        assertEquals(1, mob.cast);
        for (int i = 0; i < 40; i++) mob.tick();
        assertFalse(mob.isSpellcasting());
        assertEquals(IllagerArmPose.CROSSED, mob.getArmPose());
        assertEquals(1, mob.cast);
    }
}
