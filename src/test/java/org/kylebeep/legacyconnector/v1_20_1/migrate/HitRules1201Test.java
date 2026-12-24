package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Which of a legacy mod's projectiles can be hit back. */
class HitRules1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void fireballsAreHitBackButForTheSmallOnes() throws Exception {
        assertTrue(HitRules1201.hittable(Allocated.of(LargeFireball.class)));
        assertFalse(HitRules1201.hittable(Allocated.of(SmallFireball.class)));
        assertFalse(HitRules1201.hittable(Allocated.of(Snowball.class)));
        assertFalse(HitRules1201.pickable(Allocated.of(LargeFireball.class))); // the game's own keeps its tag
    }
}
