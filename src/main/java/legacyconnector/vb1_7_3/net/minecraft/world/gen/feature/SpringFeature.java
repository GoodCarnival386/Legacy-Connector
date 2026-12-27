package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenLiquids}: a spring in a stone wall that is open to one side. */
public class SpringFeature extends Feature {
    private int liquidBlockId;

    public SpringFeature(int liquidBlockId) {
        this.liquidBlockId = liquidBlockId;
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        if (world.getBlockId(x, y + 1, z) != ROCK || world.getBlockId(x, y - 1, z) != ROCK) return false;
        int here = world.getBlockId(x, y, z);
        if (here != 0 && here != ROCK) return false;
        int rock = 0, open = 0;
        for (int[] side : SIDES) {
            if (world.getBlockId(x + side[0], y + side[1], z + side[2]) == ROCK) rock++;
            if (world.isAir(x + side[0], y + side[1], z + side[2])) open++;
        }
        if (rock == 3 && open == 1) {
            world.setBlock(x, y, z, liquidBlockId);
            // the fluid flows at once instead of waiting for its tick
            world.instantBlockUpdateEnabled = true;
            try {
                Block.BLOCKS[liquidBlockId].onTick(world, x, y, z, random);
            } finally {
                world.instantBlockUpdateEnabled = false;
            }
        }
        return true;
    }

    private static final int ROCK = 1;
    private static final int[][] SIDES = {{-1, 0, 0}, {1, 0, 0}, {0, 0, -1}, {0, 0, 1}};
}
