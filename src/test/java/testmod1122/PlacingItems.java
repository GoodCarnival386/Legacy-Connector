package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemBlock;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** Block items and tools of a mod with answers of their own. */
public final class PlacingItems {
    private PlacingItems() {}

    public static class Plain extends Block {
        public Plain() {
            super(Material.ROCK);
        }
    }

    /** Keeps the kind in the tag and places the block state of that number. */
    public static class TagKinds extends ItemBlock {
        public TagKinds(Block block) {
            super(block);
        }

        @Override
        public int getMetadata(ItemStack stack) {
            return stack.hasTagCompound() ? stack.getTagCompound().getInteger("kind") : 0;
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }
    }

    /** Stays in the grid and wears by one use; the second use breaks it. */
    public static class Wearing extends Item {
        public Wearing() {
            setMaxStackSize(1);
            setMaxDamage(1);
        }

        @Override
        public boolean hasContainerItem(ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack getContainerItem(ItemStack stack) {
            return new ItemStack(this, 1, stack.getItemDamage() + 1);
        }
    }
}
