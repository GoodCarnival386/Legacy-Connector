package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's swamp oak: the modern game's own feature (its successor) is placed. */
public class WorldGenSwamp extends WorldGenAbstractTree {
    public WorldGenSwamp() {
        super(false);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position) {
        // as 1.12.2: through the water down to the bed
        while (position.getY() > 1 && worldIn.getBlockState(position.down()).getMaterial() == Material.WATER) position = position.down();
        return mcc$modernTree(worldIn, net.minecraft.data.worldgen.features.TreeFeatures.SWAMP_OAK, rand, position);
    }
}
