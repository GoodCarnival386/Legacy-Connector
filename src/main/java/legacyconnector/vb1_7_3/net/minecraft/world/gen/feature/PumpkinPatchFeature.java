package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenPumpkin}: pumpkins on grass, each turned at random. */
public class PumpkinPatchFeature extends Feature {
    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        for (int attempt = 0; attempt < 64; attempt++) {
            int px = x + random.nextInt(8) - random.nextInt(8);
            int py = y + random.nextInt(4) - random.nextInt(4);
            int pz = z + random.nextInt(8) - random.nextInt(8);
            if (world.isAir(px, py, pz) && world.getBlockId(px, py - 1, pz) == 2 && Block.BLOCKS[86].canPlaceAt(world, px, py, pz))
                world.setBlockWithoutNotifyingNeighbors(px, py, pz, 86, random.nextInt(4));
        }
        return true;
    }
}
