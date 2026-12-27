package legacyconnector.vb1_7_3.net.minecraft.world.dimension;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.util.math.Vec3d;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.Biome;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.source.FixedBiomeSource;

/** Beta's unused sky dimension, which mods open: one biome, a sun that stands still, violet fog and clouds below the islands. */
public class SkylandsDimension extends Dimension {
    @Override
    public void initBiomeSource() {
        biomeSource = new FixedBiomeSource(Biome.SKY, 0.5, 0);
        id = 1;
    }

    @Override
    public legacyconnector.vb1_7_3.net.minecraft.world.chunk.ChunkSource createChunkGenerator() {
        return new legacyconnector.vb1_7_3.net.minecraft.world.gen.chunk.SkyChunkGenerator(world, world.getSeed());
    }

    @Override
    public float getTimeOfDay(long time, float partial) {
        return 0;
    }

    @Override
    public float[] getBackgroundColor(float time, float partial) {
        return null;
    }

    @Override
    public Vec3d getFogColor(float time, float partial) {
        float daylight = Math.max(0, Math.min(1, (float) Math.cos(time * Math.PI * 2) * 2 + 0.5F));
        float redGreen = 0x80 / 255F * (daylight * 0.94F + 0.06F);
        return Vec3d.create(redGreen, redGreen, 0xA0 / 255F * (daylight * 0.91F + 0.09F));
    }

    @Override
    public boolean hasGround() {
        return false;
    }

    @Override
    public float getCloudHeight() {
        return 8;
    }

    @Override
    public boolean isValidSpawnPoint(int x, int z) {
        int block = world.getSpawnBlockId(x, z);
        return block != 0 && Block.BLOCKS[block].material.blocksMovement();
    }
}
