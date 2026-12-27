package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDirt;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTallGrass;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityWolf;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenBlockBlob;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenMegaPineTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTaiga1;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTaiga2;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTallGrass;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenerator;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The taigas: spruces and pines, ferns, wolves and rabbits; the mega taigas with giant trees, podzol and mossy rocks. */
public class BiomeTaiga extends Biome {
    private static final WorldGenTaiga1 PINE_GENERATOR = new WorldGenTaiga1();
    private static final WorldGenTaiga2 SPRUCE_GENERATOR = new WorldGenTaiga2(false);
    private static final WorldGenMegaPineTree MEGA_PINE_GENERATOR = new WorldGenMegaPineTree(false, false);
    private static final WorldGenMegaPineTree MEGA_SPRUCE_GENERATOR = new WorldGenMegaPineTree(false, true);
    private static final WorldGenBlockBlob FOREST_ROCK_GENERATOR = new WorldGenBlockBlob(Blocks.MOSSY_COBBLESTONE, 0);
    private final Type type;

    /** 1.8's {@code BiomeGenTaiga(int id, int type)}: 0 taiga, 1 mega taiga, 2 mega spruce taiga; unnamed until the mod's setters name it. */
    public BiomeTaiga(int id, int type) {
        this(type == 1 ? Type.MEGA : type == 2 ? Type.MEGA_SPRUCE : Type.NORMAL, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeTaiga(Type type, BiomeProperties properties) {
        super(properties);
        this.type = type;
        this.spawnableCreatureList.add(new SpawnListEntry(EntityWolf.class, 8, 4, 4));
        this.spawnableCreatureList.add(new SpawnListEntry(EntityRabbit.class, 4, 2, 3));
        this.decorator.treesPerChunk = 10;
        if (mega()) {
            this.decorator.grassPerChunk = 7;
            this.decorator.deadBushPerChunk = 1;
            this.decorator.mushroomsPerChunk = 3;
        } else {
            this.decorator.grassPerChunk = 1;
            this.decorator.mushroomsPerChunk = 1;
        }
    }

    private boolean mega() {
        return type == Type.MEGA || type == Type.MEGA_SPRUCE;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        if (mega() && rand.nextInt(3) == 0) return type != Type.MEGA_SPRUCE && rand.nextInt(13) != 0 ? MEGA_PINE_GENERATOR : MEGA_SPRUCE_GENERATOR;
        return rand.nextInt(3) == 0 ? PINE_GENERATOR : SPRUCE_GENERATOR;
    }

    /** A fern four times in five. */
    @Override
    public WorldGenerator getRandomWorldGenForGrass(Random rand) {
        return new WorldGenTallGrass(rand.nextInt(5) > 0 ? BlockTallGrass.EnumType.FERN : BlockTallGrass.EnumType.GRASS);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        if (mega() && TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.ROCK)) {
            int count = rand.nextInt(3);
            for (int i = 0; i < count; ++i) {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                FOREST_ROCK_GENERATOR.generate(worldIn, rand, worldIn.getHeight(pos.add(x, 0, z)));
            }
        }
        DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.FERN);
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.FLOWERS)) mcc$doublePlants(worldIn, rand, pos, 7);
        super.decorate(worldIn, rand, pos);
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        if (!mega()) {
            generateBiomeTerrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal);
            return;
        }
        IBlockState top = Blocks.GRASS.getDefaultState();
        if (noiseVal > 1.75D) top = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT);
        else if (noiseVal > -0.95D) top = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.PODZOL);
        mcc$terrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal, top, Blocks.DIRT.getDefaultState());
    }

    public enum Type {
        NORMAL, MEGA, MEGA_SPRUCE
    }
}
