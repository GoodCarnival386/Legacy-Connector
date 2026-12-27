package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenReed}: sugar cane two to four high beside water. */
public class SugarCanePatchFeature extends Feature {
    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        for (int attempt = 0; attempt < 20; attempt++) {
            int px = x + random.nextInt(4) - random.nextInt(4);
            int pz = z + random.nextInt(4) - random.nextInt(4);
            if (!world.isAir(px, y, pz) || !(water(world, px - 1, y - 1, pz) || water(world, px + 1, y - 1, pz)
                    || water(world, px, y - 1, pz - 1) || water(world, px, y - 1, pz + 1))) continue;
            int height = 2 + random.nextInt(random.nextInt(3) + 1);
            for (int i = 0; i < height; i++)
                if (Block.BLOCKS[83].canGrow(world, px, y + i, pz)) world.setBlockWithoutNotifyingNeighbors(px, y + i, pz, 83);
        }
        return true;
    }

    private static boolean water(World world, int x, int y, int z) {
        return world.getMaterial(x, y, z) == Material.WATER;
    }
}
