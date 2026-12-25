package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1710.OwnEffect1710;

/** 1.7.10 kept the very object a mod gave on the entity and asked it to merge and to tick ({@code PotionEffect.combine}, {@code onUpdate}). */
class OwnEffect1710Test {
    @BeforeAll
    static void boot() throws Exception {
        EnchantmentRules1710Test.bootstrap();
    }

    @Test
    void theModsObjectMergesTheEffectGivenAgain() {
        var own = new OwnEffect1710(legacyconnector.v1_7_10.net.minecraft.potion.Potion.poison.id, 100);
        MobEffectInstance live = own.mcc$modern();
        live.update(new MobEffectInstance(MobEffects.POISON, 500));
        assertEquals(1, own.merged);
        assertEquals(100, live.getDuration(), "this mod's effect does not start again");
        assertSame(own, PotionEffect.mcc$wrap(live), "the entity shows the mod its own object");
    }

    @Test
    void theModsObjectTicksAndEndsItself() {
        var own = new OwnEffect1710(legacyconnector.v1_7_10.net.minecraft.potion.Potion.poison.id, 100);
        MobEffectInstance live = own.mcc$modern();
        int ticks = 0;
        while (live.tick(null, () -> {}) && ticks < 200) ticks++;
        assertEquals(90, ticks, "over with ten ticks left");
        assertEquals(10, live.getDuration());
        assertEquals(10, new MobEffectInstance(live).getDuration(), "a copy has the time that is left");
        assertTrue(own.performed > 0, "the mod's own performEffect");
    }

    @Test
    void aPlainEffectStaysTheGames() {
        MobEffectInstance plain = new PotionEffect(legacyconnector.v1_7_10.net.minecraft.potion.Potion.poison.id, 100).mcc$modern();
        assertSame(MobEffectInstance.class, plain.getClass());
        assertTrue(plain.update(new MobEffectInstance(MobEffects.POISON, 500)));
        assertEquals(500, plain.getDuration());
        assertFalse(PotionEffect.mcc$wrap(plain) instanceof OwnEffect1710);
    }
}
