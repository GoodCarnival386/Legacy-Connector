package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStairs;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;

/** A mod's stairs, and a block that allows silk touch although it keeps a tile entity. */
public final class HalfShapes {
    private HalfShapes() {}

    public static class Stairs extends BlockStairs {
        public Stairs(Block model) {
            super(model.getDefaultState());
        }
    }

    public static class Spawner extends Block {
        public Spawner() {
            super(Material.ROCK);
        }

        @Override
        protected boolean canSilkHarvest() {
            return true;
        }

        @Override
        public boolean hasTileEntity(IBlockState state) {
            return true;
        }
    }
}
