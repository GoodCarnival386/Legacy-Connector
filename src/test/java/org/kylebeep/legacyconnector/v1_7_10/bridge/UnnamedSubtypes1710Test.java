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
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta(); // the damage value of an unregistered item's stack
        GeneratedTranslations.putBundled("en_US", "tile.unnamedRock0.name", "Elven Rock");
        GeneratedTranslations.putBundled("en_US", "tile.unnamedRock1.name", "Smooth Elven Rock");
        GeneratedTranslations.putBundled("en_US", "item.example:unnamedGem0.name", "Gem");
        GeneratedTranslations.putBundled("en_US", "item.example:unnamedGem2.name", "Cut Gem");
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
            seen = BlockBridge.nameBeforeItIsSet(item, 1, "Example:" + name);
            return super.setBlockName(name);
        }
    }

    @Test
    void aBlockThatRegistersItselfWhileItIsNamed() {
        Rock rock = new Rock();
        rock.setBlockName("unnamedRock");
        assertEquals("smooth_elven_rock", rock.seen);
        assertEquals("tile.unnamedRock", rock.getUnlocalizedName());
        assertNull(BlockBridge.nameBeforeItIsSet(rock.item, 1, "Example:other"), "it has a name now: that one counts");
    }

    @Test
    void anItemUnderItsFullName() {
        Item gem = new Item() {
            @Override
            public String getUnlocalizedName(ItemStack stack) {
                return super.getUnlocalizedName(stack) + stack.getItemDamage();
            }
        };
        assertEquals("cut_gem", BlockBridge.nameBeforeItIsSet(gem, 2, "example:unnamedGem"));
        assertNull(BlockBridge.nameBeforeItIsSet(gem, 0, "example:unnamedGem"), "damage 0 is the item itself");
        assertNull(BlockBridge.nameBeforeItIsSet(gem, 3, "example:unnamedGem"), "no text in the lang file");
        assertEquals("item.null", gem.getUnlocalizedName(), "left as it was");
    }
}
