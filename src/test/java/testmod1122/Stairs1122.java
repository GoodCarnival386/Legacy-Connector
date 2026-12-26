package testmod1122;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStairs;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's block that notes what is asked of it, and stairs of it that say nothing themselves. */
public final class Stairs1122 {
    private Stairs1122() {}

    public static class Noting extends Block {
        public final List<String> asked = new ArrayList<>();

        public Noting() { super(Material.ROCK); }

        @Override public void onEntityWalk(World world, BlockPos pos, Entity entity) { asked.add("walk"); }
        @Override public void updateTick(World world, BlockPos pos, IBlockState state, Random random) { asked.add("tick"); }
        @Override public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) { asked.add("show"); }
        @Override public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) { asked.add("neighbour"); }
        @Override public void onBlockAdded(World world, BlockPos pos, IBlockState state) { asked.add("added " + (state.getBlock() == this)); }
        @Override public void breakBlock(World world, BlockPos pos, IBlockState state) { asked.add("broken " + (state.getBlock() == this)); }
        @Override public int tickRate(World world) { return 7; }
        @Override public BlockRenderLayer getRenderLayer() { return BlockRenderLayer.TRANSLUCENT; }
        @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side,
                float hitX, float hitY, float hitZ) {
            asked.add("used " + side + " " + (state.getBlock() == this));
            return true;
        }
    }

    public static class Steps extends BlockStairs {
        public Steps(IBlockState model) { super(model); }
    }
}
