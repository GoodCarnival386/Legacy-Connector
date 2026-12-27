package testmod1122;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenBigTree;

/** A mod's big tree that only swaps the wood and the leaves as they are placed. */
public class Blossom1122 extends WorldGenBigTree {
    public int wood;
    public int leaves;

    public Blossom1122() {
        super(false);
    }

    @Override
    public void setBlockAndNotifyAdequately(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock() == Blocks.LEAVES) {
            leaves++;
            state = Blocks.GLASS.getDefaultState();
        } else if (state.getBlock() == Blocks.LOG) {
            wood++;
            state = Blocks.GOLD_BLOCK.getDefaultState();
        }
        super.setBlockAndNotifyAdequately(world, pos, state);
    }

    public boolean grow(World world, BlockPos pos, long seed) {
        return generate(world, new Random(seed), pos);
    }
}
