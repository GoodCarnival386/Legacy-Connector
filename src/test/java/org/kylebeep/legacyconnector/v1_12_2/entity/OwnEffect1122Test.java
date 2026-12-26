package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnEffect1122;

/** 1.12.2 kept the very object a mod gave on the entity and asked it to merge and to tick ({@code PotionEffect.combine}, {@code onUpdate}). */
class OwnEffect1122Test {
    @BeforeAll
    static void boot() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theModsObjectMergesTheEffectGivenAgain() {
        var own = new OwnEffect1122(legacyconnector.v1_12_2.net.minecraft.init.MobEffects.POISON, 100);
        MobEffectInstance live = own.mcc$toModern();
        live.update(new MobEffectInstance(MobEffects.POISON, 500));
        assertEquals(1, own.merged);
        assertEquals(100, live.getDuration(), "this mod's effect does not start again");
        assertSame(own, PotionEffect.mcc$fromModern(live), "the entity shows the mod its own object");
    }

    @Test
    void theModsObjectTicksAndEndsItself() {
        var own = new OwnEffect1122(legacyconnector.v1_12_2.net.minecraft.init.MobEffects.POISON, 100);
        MobEffectInstance live = own.mcc$toModern();
        int ticks = 0;
        while (live.tick(null, () -> {}) && ticks < 200) ticks++;
        assertEquals(90, ticks, "over with ten ticks left");
        assertEquals(10, live.getDuration());
        assertEquals(10, new MobEffectInstance(live).getDuration(), "a copy has the time that is left");
        assertTrue(own.performed > 0, "the mod's own performEffect");
    }

    @Test
    void aPlainEffectStaysTheGames() {
        MobEffectInstance plain = new PotionEffect(legacyconnector.v1_12_2.net.minecraft.init.MobEffects.POISON, 100).mcc$toModern();
        assertSame(MobEffectInstance.class, plain.getClass());
        assertTrue(plain.update(new MobEffectInstance(MobEffects.POISON, 500)));
        assertEquals(500, plain.getDuration());
        assertFalse(PotionEffect.mcc$fromModern(plain) instanceof OwnEffect1122);
    }
}
