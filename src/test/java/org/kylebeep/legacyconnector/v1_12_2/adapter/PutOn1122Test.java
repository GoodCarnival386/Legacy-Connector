package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemArmor;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnKinds1122;

/** A click with a mod's armour or wings puts them on, and only where nothing is worn (1.12.2's ItemArmor and ItemElytra, from the bytecode). */
class PutOn1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void putsOn(Item item, EntityEquipmentSlot slot) throws ReflectiveOperationException {
        var player = Allocated.of(OwnKinds1122.Dresser.class);
        player.slots = new EnumMap<>(EntityEquipmentSlot.class);
        var held = new ItemStack(item);
        player.slots.put(EntityEquipmentSlot.MAINHAND, held);
        assertTrue(new ItemCallbacks1122(item).rightClick, "the host asks the item");
        assertEquals(EnumActionResult.SUCCESS, item.onItemRightClick(null, player, EnumHand.MAIN_HAND).getType());
        assertTrue(held.isEmpty());
        var worn = player.slots.get(slot);
        assertSame(item, worn.getItem());
        assertEquals(1, worn.getCount());

        var second = new ItemStack(item);
        player.slots.put(EntityEquipmentSlot.MAINHAND, second);
        assertEquals(EnumActionResult.FAIL, item.onItemRightClick(null, player, EnumHand.MAIN_HAND).getType());
        assertEquals(1, second.getCount());
        assertSame(worn, player.slots.get(slot));
    }

    @Test
    void armourGoesToItsSlot() throws ReflectiveOperationException {
        putsOn(new ItemArmor(ItemArmor.ArmorMaterial.IRON, 0, EntityEquipmentSlot.LEGS), EntityEquipmentSlot.LEGS);
    }

    @Test
    void wingsGoOnTheChest() throws ReflectiveOperationException {
        putsOn(new OwnKinds1122.Wings(), EntityEquipmentSlot.CHEST);
    }
}
