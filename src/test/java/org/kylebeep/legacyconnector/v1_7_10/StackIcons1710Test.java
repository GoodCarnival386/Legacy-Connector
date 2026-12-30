package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.world.World;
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

    /** A tool whose mode is its picture: the old game read the icon field for every drawing. */
    @Test
    void anIconSetWhileTheGameRunsCounts() {
        assertTrue(Assets1710.stackIcons(new Moded()), "set as it ticks");
        assertTrue(Assets1710.stackIcons(new Moded() {}), "in a super class");
        assertFalse(Assets1710.stackIcons(new Registered()), "set where icons are registered, or in the constructor");
    }

    private static class Moded extends Item {
        private IIcon other;

        @Override
        public void registerIcons(IIconRegister register) {
            itemIcon = register.registerIcon("a");
            other = register.registerIcon("b");
        }

        @Override
        public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
            itemIcon = other;
        }
    }

    private static final class Registered extends Item {
        private Registered() {
            itemIcon = null;
        }

        @Override
        public void registerIcons(IIconRegister register) {
            own(register, "a");
        }

        private void own(IIconRegister register, String name) {
            itemIcon = register.registerIcon(name);
        }
    }
}
