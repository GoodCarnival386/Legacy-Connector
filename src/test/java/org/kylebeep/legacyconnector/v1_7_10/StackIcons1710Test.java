package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Items whose icon follows the stack (its NBT) are drawn per stack, not from one static model. */
class StackIcons1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void bothIconMethodsOfAStackCount() {
        assertFalse(Assets1710.stackIcons(new Item()));
        assertTrue(Assets1710.stackIcons(new Item() {
            @Override
            public IIcon getIcon(ItemStack stack, int pass) {
                return null;
            }
        }));
        // slots and drops asked this one alone for an icon of one pass (Mekanism's walkie-talkie, RFTools' modules, BuildCraft's list)
        assertTrue(Assets1710.stackIcons(new Item() {
            @Override
            public IIcon getIconIndex(ItemStack stack) {
                return null;
            }
        }));
    }
}
