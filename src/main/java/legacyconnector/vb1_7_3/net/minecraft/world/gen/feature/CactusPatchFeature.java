package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenCactus}: columns of one to three cacti where the block may stay. */
public class CactusPatchFeature extends Feature {
    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        for (int attempt = 0; attempt < 10; attempt++) {
            int px = x + random.nextInt(8) - random.nextInt(8);
            int py = y + random.nextInt(4) - random.nextInt(4);
            int pz = z + random.nextInt(8) - random.nextInt(8);
            if (!world.isAir(px, py, pz)) continue;
            int height = 1 + random.nextInt(random.nextInt(3) + 1);
            for (int i = 0; i < height; i++)
                if (Block.BLOCKS[81].canGrow(world, px, py + i, pz)) world.setBlockWithoutNotifyingNeighbors(px, py + i, pz, 81);
        }
        return true;
    }
}
