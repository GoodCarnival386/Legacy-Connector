package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemBlock;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.pack.GeneratedTranslations;

/** Subtypes of a block or item that registers itself inside its name setter are named in the first start of a game folder already. */
class UnnamedSubtypes1710Test {
    @org.junit.jupiter.api.BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
        GeneratedTranslations.putBundled("en_US", "tile.unnamedRock0.name", "Elven Rock");
        GeneratedTranslations.putBundled("en_US", "tile.unnamedRock1.name", "Smooth Elven Rock");
        GeneratedTranslations.putBundled("en_US", "item.example:unnamedGem0.name", "Gem");
        GeneratedTranslations.putBundled("en_US", "item.example:unnamedGem2.name", "Cut Gem");
    }

    /** Asked while the item is being registered: before it has a modern item, only then does its stack keep a damage value. */
    private static String asked(Item item, int meta, String registered) {
        try {
            var field = ItemBridge.class.getDeclaredField("discovering");
            field.setAccessible(true);
            Object outer = field.get(null);
            field.set(null, item);
            try {
                return BlockBridge.nameBeforeItIsSet(item, meta, registered);
            } finally {
                field.set(null, outer);
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static class Rock extends Block {
        String seen;
        Item item;

        Rock() {
            super(Material.rock);
        }

        @Override
        public Block setBlockName(String name) {
            item = new ItemBlock(this) {
                @Override
                public String getUnlocalizedName(ItemStack stack) {
                    return super.getUnlocalizedName(stack) + stack.getItemDamage();
                }
            };
            seen = asked(item, 1, "Example:" + name);
            return super.setBlockName(name);
        }
    }

    @Test
    void aBlockThatRegistersItselfWhileItIsNamed() {
        Rock rock = new Rock();
        rock.setBlockName("unnamedRock");
        assertEquals("smooth_elven_rock", rock.seen);
        assertEquals("tile.unnamedRock", rock.getUnlocalizedName());
        assertNull(asked(rock.item, 1, "Example:other"), "it has a name now: that one counts");
    }

    @Test
    void anItemUnderItsFullName() {
        Item gem = new Item() {
            @Override
            public String getUnlocalizedName(ItemStack stack) {
                return super.getUnlocalizedName(stack) + stack.getItemDamage();
            }
        };
        assertEquals("cut_gem", asked(gem, 2, "example:unnamedGem"));
        assertNull(asked(gem, 0, "example:unnamedGem"), "damage 0 is the item itself");
        assertNull(asked(gem, 3, "example:unnamedGem"), "no text in the lang file");
        assertEquals("item.null", gem.getUnlocalizedName(), "left as it was");
    }
}
