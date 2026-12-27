package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenTallGrass}: 128 tries for a plant block of one metadata around the ground below the point. */
public class GrassPatchFeature extends Feature {
    private int tallGrassBlockId;
    private int tallGrassBlockMeta;

    public GrassPatchFeature(int blockId, int meta) {
        tallGrassBlockId = blockId;
        tallGrassBlockMeta = meta;
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        // down through air and leaves to the ground
        for (int id; ((id = world.getBlockId(x, y, z)) == 0 || id == 18) && y > 0; ) y--;
        for (int attempt = 0; attempt < 128; attempt++) {
            int px = x + random.nextInt(8) - random.nextInt(8);
            int py = y + random.nextInt(4) - random.nextInt(4);
            int pz = z + random.nextInt(8) - random.nextInt(8);
            if (world.isAir(px, py, pz) && Block.BLOCKS[tallGrassBlockId].canGrow(world, px, py, pz))
                world.setBlockWithoutNotifyingNeighbors(px, py, pz, tallGrassBlockId, tallGrassBlockMeta);
        }
        return true;
    }
}
