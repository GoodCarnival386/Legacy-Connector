package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** The nether's decorator does nothing: its chunk generator places everything. */
public class BiomeHellDecorator extends BiomeDecorator {
    @Override
    public void decorate(World worldIn, Random random, Biome biome, BlockPos pos) {}
}
