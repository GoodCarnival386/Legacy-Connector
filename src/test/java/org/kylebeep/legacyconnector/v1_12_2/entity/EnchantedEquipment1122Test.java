package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.DifficultyInstance;
import legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What 1.12.2 enchants of a mob's equipment by difficulty, and how often: read in its bytecode, 0.25 f for the main hand, 0.5 f for each armour piece. */
class EnchantedEquipment1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Fighter extends EntityZombie {
        final Map<EntityEquipmentSlot, ItemStack> gear = new EnumMap<>(EntityEquipmentSlot.class);

        Fighter() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) {
            return gear.getOrDefault(slot, ItemStack.EMPTY);
        }

        @Override
        public void setItemStackToSlot(EntityEquipmentSlot slot, ItemStack stack) {
            gear.put(slot, stack);
        }

        void roll(DifficultyInstance difficulty) {
            gear.put(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            gear.put(EntityEquipmentSlot.OFFHAND, new ItemStack(Items.IRON_SWORD));
            gear.put(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            gear.put(EntityEquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            gear.put(EntityEquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            gear.put(EntityEquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            setEnchantmentBasedOnDifficulty(difficulty);
        }
    }

    private static void count(DifficultyInstance difficulty) {
        float f = difficulty.getClampedAdditionalDifficulty();
        int mobs = 4000;
        var enchanted = new EnumMap<EntityEquipmentSlot, Integer>(EntityEquipmentSlot.class);
        var mob = new Fighter();
        for (int i = 0; i < mobs; i++) {
            mob.roll(difficulty);
            mob.gear.forEach((slot, stack) -> {
                var on = EnchantmentHelper.getEnchantments(stack);
                if (on.isEmpty()) return;
                enchanted.merge(slot, 1, Integer::sum);
                on.keySet().forEach(e -> {
                    assertFalse(e.isTreasureEnchantment(), () -> "treasure " + e.getRegistryName());
                    assertFalse(e.isCurse(), () -> "curse " + e.getRegistryName());
                });
            });
        }
        for (var slot : EntityEquipmentSlot.values()) {
            double chance = slot == EntityEquipmentSlot.OFFHAND ? 0.0D : (slot == EntityEquipmentSlot.MAINHAND ? 0.25D : 0.5D) * f;
            // six standard deviations: a right count fails once in half a billion
            assertEquals(chance, enchanted.getOrDefault(slot, 0) / (double) mobs, 6.0D * Math.sqrt(chance * (1.0D - chance) / mobs), slot + " at " + f);
        }
    }

    @Test
    void theMainHandAndTheArmourAreEnchantedAsOftenAsInTheOriginal() {
        var hardest = new DifficultyInstance(EnumDifficulty.HARD, 1512000L, 3600000L, 1.0F);
        assertEquals(1.0F, hardest.getClampedAdditionalDifficulty());
        count(hardest);
        var middle = new DifficultyInstance(EnumDifficulty.HARD, 400000L, 1000000L, 1.0F);
        assertTrue(middle.getClampedAdditionalDifficulty() > 0.1F && middle.getClampedAdditionalDifficulty() < 0.9F);
        count(middle);
    }

    @Test
    void nothingIsEnchantedWhereItIsEasy() {
        count(new DifficultyInstance(EnumDifficulty.EASY, 0L, 0L, 0.0F));
    }
}
