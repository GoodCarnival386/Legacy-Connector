package testmod1122;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeProvider;

/** A dark world of air (or of another block) and one biome, with a seed and no game behind it: what a structure is laid out and built in. */
public class Cavern1122 extends World {
    public final Map<BlockPos, IBlockState> states = new HashMap<>();
    private final IBlockState filling;
    private final long seed;
    private final Biome biome;

    public Cavern1122(long seed, Biome biome, IBlockState filling) {
        super((net.minecraft.world.level.LevelAccessor) null);
        this.seed = seed;
        this.biome = biome;
        this.filling = filling;
    }

    public Cavern1122(long seed) {
        this(seed, Biomes.PLAINS, Blocks.AIR.getDefaultState());
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        return states.getOrDefault(pos, filling);
    }

    @Override
    public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
        states.put(new BlockPos(pos), state);
        return true;
    }

    @Override
    public boolean isAirBlock(BlockPos pos) {
        return getBlockState(pos).getBlock() == Blocks.AIR;
    }

    @Override
    public void playEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, int type, BlockPos pos, int data) {}

    @Override
    public void notifyNeighborsOfStateChange(BlockPos pos, legacyconnector.v1_12_2.net.minecraft.block.Block block, boolean observers) {}

    @Override
    public TileEntity getTileEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getLight(BlockPos pos) {
        return 0;
    }

    @Override
    public int getSeaLevel() {
        return 63;
    }

    @Override
    public long getSeed() {
        return seed;
    }

    @Override
    public Random setRandomSeed(int x, int z, int salt) {
        return new Random(x * 341873128712L + z * 132897987541L + seed + salt);
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        return biome;
    }

    @Override
    public BiomeProvider getBiomeProvider() {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(BlockPos pos) {
                return biome;
            }
        };
    }
}
