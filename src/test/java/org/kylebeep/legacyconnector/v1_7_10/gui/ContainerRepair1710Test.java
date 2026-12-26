package org.kylebeep.legacyconnector.v1_7_10.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.LinkedHashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentData;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.ContainerRepair;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryCraftResult;
import legacyconnector.v1_7_10.net.minecraft.item.ItemEnchantedBook;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The levels 1.7.10's {@code ContainerRepair} asks for, which mods' own anvils use. The numbers follow from {@code updateRepairOutput}'s bytecode. */
class ContainerRepair1710Test {
    private static final int SHARPNESS = 16, SMITE = 17, UNBREAKING = 34;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class Anvil extends ContainerRepair {
        final InventoryCraftResult out;

        Anvil(InventoryBasic in, InventoryCraftResult out) {
            super(in, out, null, 0, 0, 0, null);
            this.out = out;
        }
    }

    private static Anvil anvil(ItemStack left, ItemStack right, String name) {
        InventoryBasic in = new InventoryBasic("Repair", true, 2);
        in.setInventorySlotContents(0, left);
        in.setInventorySlotContents(1, right);
        Anvil anvil = new Anvil(in, new InventoryCraftResult());
        if (name == null) anvil.updateRepairOutput();
        else {
            var field = org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> ContainerRepair.class.getDeclaredField("repairedItemName"));
            field.setAccessible(true);
            org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> field.set(anvil, name));
            anvil.updateRepairOutput();
        }
        return anvil;
    }

    private static ItemStack sword(int... enchantments) {
        ItemStack stack = new ItemStack(Items.diamond_sword);
        Map<Integer, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < enchantments.length; i += 2) map.put(enchantments[i], enchantments[i + 1]);
        if (!map.isEmpty()) EnchantmentHelper.setEnchantments(map, stack);
        return stack;
    }

    private static ItemStack book(int enchantment, int level) {
        return ((ItemEnchantedBook) Items.enchanted_book).getEnchantedItemStack(new EnchantmentData(enchantment, level));
    }

    @Test
    void aNameCostsSevenOrFivePerItem() {
        assertEquals(7, anvil(sword(), null, "Edge").maximumCost);
        assertEquals(15, anvil(new ItemStack(Items.stick, 3), null, "Twig").maximumCost);
        Anvil stack = anvil(new ItemStack(Items.stick, 64), null, "Twig");
        assertEquals(39, stack.maximumCost);
        assertNotNull(stack.out.getStackInSlot(0));
    }

    @Test
    void aSecondNameCostsHalfMore() {
        ItemStack named = sword();
        named.setStackDisplayName("Edge");
        assertEquals(10, anvil(named, null, "Point").maximumCost);
    }

    @Test
    void enchantmentsMakeARepairDearer() {
        ItemStack worn = sword(SHARPNESS, 3, UNBREAKING, 2);
        worn.setItemDamage(100);
        assertEquals(13, anvil(worn, new ItemStack(Items.diamond), null).maximumCost);
    }

    @Test
    void onlyTheLevelsGainedAreCharged() {
        Anvil anvil = anvil(sword(SHARPNESS, 2), sword(SHARPNESS, 2), null);
        assertEquals(5, anvil.maximumCost);
        assertEquals(3, EnchantmentHelper.getEnchantments(anvil.out.getStackInSlot(0)).get(SHARPNESS));
    }

    @Test
    void aBookCostsHalf() {
        assertEquals(5, anvil(sword(), book(SHARPNESS, 3), null).maximumCost);
    }

    @Test
    void anEnchantmentThatDoesNotFitCostsItsLevels() {
        Anvil anvil = anvil(sword(SHARPNESS, 2), book(SMITE, 3), null);
        assertEquals(4, anvil.maximumCost);
        assertNull(EnchantmentHelper.getEnchantments(anvil.out.getStackInSlot(0)).get(SMITE));
    }

    @Test
    void nothingToDoGivesNothing() {
        assertNull(anvil(sword(), null, null).out.getStackInSlot(0));
        assertEquals(0, anvil(null, null, null).maximumCost);
    }
}
