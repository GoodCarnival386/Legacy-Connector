package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenDeadBush}: four tries for a plant block around the ground below the point. */
public class DeadBushPatchFeature extends Feature {
    private int deadBushBlockId;

    public DeadBushPatchFeature(int blockId) {
        deadBushBlockId = blockId;
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        // down through air and leaves to the ground
        for (int id; ((id = world.getBlockId(x, y, z)) == 0 || id == 18) && y > 0; ) y--;
        for (int attempt = 0; attempt < 4; attempt++) {
            int px = x + random.nextInt(8) - random.nextInt(8);
            int py = y + random.nextInt(4) - random.nextInt(4);
            int pz = z + random.nextInt(8) - random.nextInt(8);
            if (world.isAir(px, py, pz) && Block.BLOCKS[deadBushBlockId].canGrow(world, px, py, pz))
                world.setBlockWithoutNotifyingNeighbors(px, py, pz, deadBushBlockId);
        }
        return true;
    }
}
