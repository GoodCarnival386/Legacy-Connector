package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.util.math.MathHelper;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenClay}: a vein of clay through sand, started under water. */
public class ClayOreFeature extends Feature {
    private int clayBlockId = 82;
    private int blockCount;

    public ClayOreFeature(int blockCount) {
        this.blockCount = blockCount;
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        if (world.getMaterial(x, y, z) != Material.WATER) return false;
        float angle = random.nextFloat() * (float) Math.PI;
        double x1 = x + 8 + MathHelper.sin(angle) * blockCount / 8.0F, x2 = x + 8 - MathHelper.sin(angle) * blockCount / 8.0F;
        double z1 = z + 8 + MathHelper.cos(angle) * blockCount / 8.0F, z2 = z + 8 - MathHelper.cos(angle) * blockCount / 8.0F;
        double y1 = y + random.nextInt(3) + 2, y2 = y + random.nextInt(3) + 2;
        for (int i = 0; i <= blockCount; i++) {
            double cx = x1 + (x2 - x1) * i / blockCount, cy = y1 + (y2 - y1) * i / blockCount, cz = z1 + (z2 - z1) * i / blockCount;
            double scale = random.nextDouble() * blockCount / 16.0D;
            double radius = ((MathHelper.sin(i * (float) Math.PI / blockCount) + 1.0F) * scale + 1.0D) / 2.0D;
            for (int bx = MathHelper.floor(cx - radius); bx <= MathHelper.floor(cx + radius); bx++)
                for (int by = MathHelper.floor(cy - radius); by <= MathHelper.floor(cy + radius); by++)
                    for (int bz = MathHelper.floor(cz - radius); bz <= MathHelper.floor(cz + radius); bz++) {
                        double dx = (bx + 0.5D - cx) / radius, dy = (by + 0.5D - cy) / radius, dz = (bz + 0.5D - cz) / radius;
                        if (dx * dx + dy * dy + dz * dz < 1.0D && world.getBlockId(bx, by, bz) == 12)
                            world.setBlockWithoutNotifyingNeighbors(bx, by, bz, clayBlockId);
                    }
        }
        return true;
    }
}
