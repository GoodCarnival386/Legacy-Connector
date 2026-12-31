package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_6_4.forward.Forward152Calls;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentDamage;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.OldMods;
import testmod1710.OldAnswers1710;

/** The damage enchantments of 1.5.2 and older: whole numbers, with 2.75 and 4.5 a level instead of 1.25 and 2.5. */
class OldEnchantmentDamage1710Test {
    private static EntityLivingBase zombie, spider;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        // without a world: only the kind is asked
        zombie = Allocated.of(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie.class);
        spider = Allocated.of(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider.class);
    }

    @Test
    void aModForItAsksTheGamesOwn() {
        var sharpness = new EnchantmentDamage(210, 1, 0);
        var smite = new EnchantmentDamage(211, 1, 1);
        var bane = new EnchantmentDamage(212, 1, 2);
        assertEquals(8, Forward152Calls.calcModifierLiving(sharpness, 3, zombie));
        assertEquals(13, Forward152Calls.calcModifierLiving(smite, 3, zombie));
        assertEquals(0, Forward152Calls.calcModifierLiving(smite, 3, spider));
        assertEquals(13, Forward152Calls.calcModifierLiving(bane, 3, spider));
        assertEquals(0, Forward152Calls.calcModifierLiving(bane, 3, zombie));
    }

    @Test
    void aModsOwnNumberIsAskedAndItsSuperCallIsTheGames() {
        var grudge = new OldAnswers1710.Grudge(213);
        assertEquals(21, Forward152Calls.calcModifierLiving(grudge, 3, zombie));
        assertEquals(13, Forward152Calls.superCalcModifierLiving(grudge, 3, zombie));
    }

    @Test
    void anOldModsSubclassKeepsTheOldFactors() throws Exception {
        assertEquals(7.5F, Enchantments1710.damage(new OldAnswers1710.Blessing(214), 3, zombie));
        var old = (Enchantment) OldMods.of("1.4.7", OldAnswers1710.Blessing.class).getConstructor(int.class).newInstance(215);
        assertEquals(13.0F, Enchantments1710.damage(old, 3, zombie));
        assertEquals(0.0F, Enchantments1710.damage(old, 3, spider));
    }
}
