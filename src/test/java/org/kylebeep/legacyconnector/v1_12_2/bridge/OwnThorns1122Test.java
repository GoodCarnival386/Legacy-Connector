package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.init.Enchantments;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraftforge.items.wrapper.EntityArmorInvWrapper;
import legacyconnector.v1_12_2.net.minecraftforge.items.wrapper.EntityHandsInvWrapper;
import org.kylebeep.legacyconnector.core.EnchantmentCalls;

/** Thorns when a mod's own attack code asks for them, and the item handlers of a living entity's slots. */
class OwnThorns1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Mob extends EntityZombie {
        Map<EntityEquipmentSlot, ItemStack> gear;
        float hurt;

        public Mob() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) {
            return gear.getOrDefault(slot, ItemStack.EMPTY);
        }

        @Override
        public Iterable<ItemStack> getArmorInventoryList() {
            return java.util.List.of(getItemStackFromSlot(EntityEquipmentSlot.FEET), getItemStackFromSlot(EntityEquipmentSlot.LEGS),
                    getItemStackFromSlot(EntityEquipmentSlot.CHEST), getItemStackFromSlot(EntityEquipmentSlot.HEAD));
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
    }

    @Test
    void thornsAnswerAModsOwnCallAndNotTheEngines() throws ReflectiveOperationException {
        Mob wearer = Allocated.of(Mob.class), attacker = Allocated.of(Mob.class);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.addEnchantment(Enchantments.THORNS, 11);
        wearer.gear = Map.of(EntityEquipmentSlot.CHEST, chest);
        EnchantmentCalls.run(wearer, () -> EnchantmentHelper.applyThornEnchantments(wearer, attacker));
        assertEquals(0, attacker.hurt, "1.21.1's own thorns answer the engine's hits");
        EnchantmentHelper.applyThornEnchantments(wearer, attacker);
        assertEquals(1, attacker.hurt);
        assertEquals(1, chest.getItemDamage(), "Forge: a plain piece loses one point");
    }

    @Test
    void theSlotsOfALivingEntity() throws ReflectiveOperationException {
        Mob mob = Allocated.of(Mob.class);
        ItemStack sword = new ItemStack(Items.IRON_SWORD), boots = new ItemStack(Items.IRON_BOOTS);
        mob.gear = Map.of(EntityEquipmentSlot.MAINHAND, sword, EntityEquipmentSlot.FEET, boots);
        var armour = new EntityArmorInvWrapper(mob);
        var hands = new EntityHandsInvWrapper(mob);
        assertEquals(4, armour.getSlots());
        assertEquals(2, hands.getSlots());
        assertTrue(armour.getStackInSlot(0) == boots);
        assertTrue(hands.getStackInSlot(0) == sword);
    }
}
