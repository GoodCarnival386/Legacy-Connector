package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSilverfish;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenMinable;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTaiga2;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenerator;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.OreGenEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The extreme hills: bare stone or gravel by the noise, spruces, emeralds and silverfish, llamas. */
public class BiomeHills extends Biome {
    private final WorldGenerator silverfishSpawner;
    private final WorldGenTaiga2 spruceGenerator = new WorldGenTaiga2(false);
    private final Type type;

    /** 1.8's {@code BiomeGenHills(int id, boolean extraTrees)}: unnamed until the mod's setters name it. */
    public BiomeHills(int id, boolean extraTrees) {
        this(extraTrees ? Type.EXTRA_TREES : Type.NORMAL, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeHills(Type type, BiomeProperties properties) {
        super(properties);
        this.silverfishSpawner = new WorldGenMinable(Blocks.MONSTER_EGG.getDefaultState().withProperty(BlockSilverfish.VARIANT, BlockSilverfish.EnumType.STONE), 9);
        if (type == Type.EXTRA_TREES) this.decorator.treesPerChunk = 3;
        this.spawnableCreatureList.add(new SpawnListEntry(EntityLlama.class, 5, 4, 6));
        this.type = type;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return rand.nextInt(3) > 0 ? spruceGenerator : super.getRandomTreeFeature(rand);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        super.decorate(worldIn, rand, pos);
        MinecraftForge.ORE_GEN_BUS.post(new OreGenEvent.Pre(worldIn, rand, pos));
        WorldGenerator emeralds = new EmeraldGenerator();
        if (TerrainGen.generateOre(worldIn, rand, emeralds, pos, OreGenEvent.GenerateMinable.EventType.EMERALD)) emeralds.generate(worldIn, rand, pos);
        for (int i = 0; i < 7; ++i) {
            BlockPos at = pos.add(rand.nextInt(16), rand.nextInt(64), rand.nextInt(16));
            if (TerrainGen.generateOre(worldIn, rand, silverfishSpawner, at, OreGenEvent.GenerateMinable.EventType.SILVERFISH)) silverfishSpawner.generate(worldIn, rand, at);
        }
        MinecraftForge.ORE_GEN_BUS.post(new OreGenEvent.Post(worldIn, rand, pos));
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        IBlockState top = Blocks.GRASS.getDefaultState(), filler = Blocks.DIRT.getDefaultState();
        if ((noiseVal < -1.0D || noiseVal > 2.0D) && type == Type.MUTATED) {
            top = filler = Blocks.GRAVEL.getDefaultState();
        } else if (noiseVal > 1.0D && type != Type.EXTRA_TREES) {
            top = filler = Blocks.STONE.getDefaultState();
        }
        mcc$terrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal, top, filler);
    }

    public enum Type {
        NORMAL, EXTRA_TREES, MUTATED
    }

    /** Single emeralds in the stone. */
    private static class EmeraldGenerator extends WorldGenerator {
        @Override
        public boolean generate(World worldIn, Random rand, BlockPos pos) {
            int count = 3 + rand.nextInt(6);
            int offset = legacyconnector.v1_12_2.net.minecraftforge.common.ForgeModContainer.fixVanillaCascading ? 8 : 0;
            for (int i = 0; i < count; i++) {
                BlockPos at = pos.add(rand.nextInt(16) + offset, rand.nextInt(28) + 4, rand.nextInt(16) + offset);
                IBlockState state = worldIn.getBlockState(at);
                if (state.getBlock().isReplaceableOreGen(state, worldIn, at, legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockMatcher.forBlock(Blocks.STONE))) {
                    worldIn.setBlockState(at, Blocks.EMERALD_ORE.getDefaultState(), 18);
                }
            }
            return true;
        }
    }
}
