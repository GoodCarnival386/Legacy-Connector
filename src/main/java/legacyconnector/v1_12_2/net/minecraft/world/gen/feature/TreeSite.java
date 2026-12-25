package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.core.worldgen.OldSmallTree;

/** The place of a small tree, asked through the generator's own methods (not a legacy class). */
abstract class TreeSite implements OldSmallTree.Site {
    private final WorldGenAbstractTree tree;
    private final World world;
    private final IBlockState wood, leaves;

    TreeSite(WorldGenAbstractTree tree, World world, IBlockState wood, IBlockState leaves) {
        this.tree = tree;
        this.world = world;
        this.wood = wood;
        this.leaves = leaves;
    }

    @Override
    public boolean room(int x, int y, int z) {
        return tree.isReplaceable(world, new BlockPos(x, y, z));
    }

    @Override
    public boolean soil(int x, int y, int z) {
        return tree.mcc$canSustain(world, new BlockPos(x, y, z));
    }

    @Override
    public void grew(int x, int y, int z) {
        tree.mcc$grew(world, new BlockPos(x, y, z), new BlockPos(x, y + 1, z));
    }

    @Override
    public void leaves(int x, int y, int z) {
        tree.setBlockAndNotifyAdequately(world, new BlockPos(x, y, z), leaves);
    }

    @Override
    public void wood(int x, int y, int z) {
        tree.setBlockAndNotifyAdequately(world, new BlockPos(x, y, z), wood);
    }
}
