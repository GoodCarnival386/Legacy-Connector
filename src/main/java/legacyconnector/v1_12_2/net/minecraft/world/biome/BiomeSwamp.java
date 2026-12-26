package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFlower;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySlime;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenFossils;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The swamp: oaks with vines, blue orchids, lily pads on pools the grass noise makes, slimes, rare fossils. */
public class BiomeSwamp extends Biome {
    /** 1.8's {@code BiomeGenSwamp(int id)}: unnamed until the mod's setters name it. */
    public BiomeSwamp(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSwamp(BiomeProperties properties) {
        super(properties);
        this.decorator.treesPerChunk = 2;
        this.decorator.flowersPerChunk = 1;
        this.decorator.deadBushPerChunk = 1;
        this.decorator.mushroomsPerChunk = 8;
        this.decorator.reedsPerChunk = 10;
        this.decorator.clayPerChunk = 1;
        this.decorator.waterlilyPerChunk = 4;
        this.decorator.sandPatchesPerChunk = 0;
        this.decorator.gravelPatchesPerChunk = 0;
        this.decorator.grassPerChunk = 5;
        this.spawnableMonsterList.add(new SpawnListEntry(EntitySlime.class, 1, 1, 1));
    }

    @Override
    public void addDefaultFlowers() {
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.BLUE_ORCHID), 10);
    }

    protected static final legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGeneratorPerlin GRASS_COLOR_NOISE = Biome.GRASS_COLOR_NOISE;

    /** Two fixed colours by the grass noise. */
    static int mcc$grass(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        return GRASS_COLOR_NOISE.getValue((double) pos.getX() * 0.0225D, (double) pos.getZ() * 0.0225D) < -0.1D ? 5011004 : 6975545;
    }

    @Override
    public int getGrassColorAtPos(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        return getModdedBiomeGrassColor(mcc$grass(pos));
    }

    @Override
    public int getFoliageColorAtPos(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        return getModdedBiomeFoliageColor(6975545);
    }

    @Override
    public String mcc$grassModifier(boolean own) {
        return own ? null : "swamp";
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return SWAMP_FEATURE;
    }

    @Override
    public BlockFlower.EnumFlowerType pickRandomFlower(Random rand, BlockPos pos) {
        return BlockFlower.EnumFlowerType.BLUE_ORCHID;
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        double noise = GRASS_COLOR_NOISE.getValue(x * 0.25D, z * 0.25D);
        if (noise > 0.0D) {
            int cx = x & 15, cz = z & 15;
            for (int y = 255; y >= 0; --y) {
                IBlockState state = chunkPrimerIn.getBlockState(cz, y, cx);
                if (state == null || state.getMaterial() == Material.AIR) continue;
                if (y == 62 && state.getBlock() != Blocks.WATER) {
                    chunkPrimerIn.setBlockState(cz, y, cx, WATER);
                    if (noise < 0.12D) chunkPrimerIn.setBlockState(cz, y + 1, cx, Blocks.WATERLILY.getDefaultState());
                }
                break;
            }
        }
        generateBiomeTerrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        super.decorate(worldIn, rand, pos);
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.FOSSIL) && rand.nextInt(64) == 0) new WorldGenFossils().generate(worldIn, rand, pos);
    }
}
