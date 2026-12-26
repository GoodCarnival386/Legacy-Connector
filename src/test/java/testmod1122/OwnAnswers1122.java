package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;

/** A mod's items and blocks that answer for themselves what the game works out otherwise. */
public final class OwnAnswers1122 {
    private OwnAnswers1122() {}

    /** Goes on the enchanting table though it never wears. */
    public static class Wand extends Item {
        @Override
        public boolean isEnchantable(ItemStack stack) {
            return true;
        }
    }

    /** Mobs walk through it above 10. */
    public static class Curtain extends Block {
        public Curtain(Material material) {
            super(material);
        }

        @Override
        public boolean isPassable(IBlockAccess world, BlockPos pos) {
            return pos.getY() > 10;
        }
    }
}
