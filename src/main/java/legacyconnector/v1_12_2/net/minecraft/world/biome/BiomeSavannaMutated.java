package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDirt;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;

/** The savanna M: stone and coarse dirt between the grass. */
public class BiomeSavannaMutated extends BiomeSavanna {
    public BiomeSavannaMutated(BiomeProperties properties) {
        super(properties);
        this.decorator.treesPerChunk = 2;
        this.decorator.flowersPerChunk = 2;
        this.decorator.grassPerChunk = 5;
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        IBlockState top = Blocks.GRASS.getDefaultState(), filler = Blocks.DIRT.getDefaultState();
        if (noiseVal > 1.75D) top = filler = Blocks.STONE.getDefaultState();
        else if (noiseVal > -0.5D) top = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT);
        mcc$terrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal, top, filler);
    }

    /** Without the savanna's tall grass. */
    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        this.decorator.decorate(worldIn, rand, this, pos);
    }
}
