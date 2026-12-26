package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockChest;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRail;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRotatedPillar;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityTippedArrow;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's pillar, rail, chest and arrow that add nothing of their own. */
public final class Turned1122 {
    private Turned1122() {}

    public static class Pillar extends BlockRotatedPillar {
        public Pillar() {
            super(Material.ROCK);
        }
    }

    public static class Rail extends BlockRail {
        public void hears(IBlockState state, World world, BlockPos pos, Block from) {
            updateState(state, world, pos, from);
        }
    }

    public static class Chest extends BlockChest {
        public Chest() {
            super(BlockChest.Type.BASIC);
        }
    }

    public static class Ember extends legacyconnector.v1_12_2.net.minecraft.block.BlockMagma {}

    public static class Glacier extends legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeSnow {
        public Glacier(boolean spikes) {
            super(spikes, new BiomeProperties("Glacier"));
        }
    }

    public static class Steppe extends legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeSavanna {
        public Steppe(float height) {
            super(new BiomeProperties("Steppe").setBaseHeight(height));
        }
    }

    public static class Head extends legacyconnector.v1_12_2.net.minecraft.block.BlockPistonExtension {}

    public static class Piston extends legacyconnector.v1_12_2.net.minecraft.block.BlockPistonBase {
        public Piston() {
            super(false);
        }
    }

    public static class Power extends Block {
        public Power() {
            super(Material.ROCK);
        }

        @Override
        public boolean canProvidePower(IBlockState state) {
            return true;
        }
    }

    public static class Dart extends EntityTippedArrow {
        public Dart(World world) {
            super(world);
        }

        public void lies(int ticks) {
            inGround = true;
            timeInGround = ticks;
            mcc$trail();
        }
    }
}
