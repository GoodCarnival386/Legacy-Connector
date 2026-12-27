package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentFireAspect;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentLootBonus;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentThorns;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import org.kylebeep.legacyconnector.core.EnchantmentCalls;
import org.kylebeep.legacyconnector.core.data.TestComponents;

/** The enchantments of the game that mods extend, and thorns when a mod's own attack code asks for them. */
class OwnThorns1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        TestComponents.bindLegacyMeta();
    }

    public static class Mob extends EntityZombie {
        ItemStack[] gear;
        float hurt;

        public Mob() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public ItemStack getEquipmentInSlot(int slot) {
            return gear[slot];
        }

        @Override
        public Random getRNG() {
            return new Random(1);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            hurt += amount;
            return true;
        }

        @Override
        public void playSound(String name, float volume, float pitch) {
        }
    }

    private static final class Fire extends EnchantmentFireAspect {
        Fire() {
            super(220, 2);
        }
    }

    private static final class Loot extends EnchantmentLootBonus {
        Loot(int id, EnumEnchantmentType type) {
            super(id, 2, type);
        }
    }

    @Test
    void aSubclassHasTheOriginalsLevels() {
        Fire fire = new Fire();
        assertEquals("enchantment.fire", fire.getName());
        assertEquals(2, fire.getMaxLevel());
        assertEquals(30, fire.getMinEnchantability(2));
        assertEquals(71, fire.getMaxEnchantability(2));
        Loot loot = new Loot(221, EnumEnchantmentType.weapon), dig = new Loot(222, EnumEnchantmentType.digger);
        assertEquals("enchantment.lootBonus", loot.getName());
        assertEquals("enchantment.lootBonusDigger", dig.getName());
        assertEquals(24, loot.getMinEnchantability(2));
        assertFalse(loot.canApplyTogether(Enchantment.silkTouch));
        assertTrue(loot.canApplyTogether(Enchantment.sharpness));
    }

    @Test
    void thornsAnswerAModsOwnCallAndNotTheEngines() throws ReflectiveOperationException {
        assertFalse(EnchantmentThorns.func_92094_a(0, new Random(1)));
        assertEquals(1, EnchantmentThorns.func_92095_b(11, new Random(1)));
        Mob wearer = Allocated.of(Mob.class), attacker = Allocated.of(Mob.class);
        Allocated.set(wearer, legacyconnector.v1_7_10.net.minecraft.entity.Entity.class, "rand", new Random(1));
        ItemStack chest = ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
        chest.addEnchantment(Enchantment.thorns, 11);
        wearer.gear = new ItemStack[] {null, null, null, chest, null};
        EnchantmentCalls.run(wearer, () -> EnchantmentHelper.func_151384_a(wearer, attacker));
        assertEquals(0, attacker.hurt, "1.21.1's own thorns answer the engine's hits");
        EnchantmentHelper.func_151384_a(wearer, attacker);
        assertEquals(1, attacker.hurt);
        assertEquals(3, chest.getItemDamage());
    }
}
