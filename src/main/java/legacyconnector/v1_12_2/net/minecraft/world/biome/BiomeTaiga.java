package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenerator;
import org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaTrees1122;

/** The taigas; the mega ones have giant spruces or pines, ferns, podzol and mossy boulders. */
public class BiomeTaiga extends Biome {
    private final Type type;

    /** 1.8's {@code BiomeGenTaiga(int id, int type)}. */
    public BiomeTaiga(int id, int type) {
        this(type == 1 ? Type.MEGA : type == 2 ? Type.MEGA_SPRUCE : Type.NORMAL, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeTaiga(Type typeIn, BiomeProperties properties) {
        super(properties);
        this.type = typeIn;
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityWolf.class, 8, 4, 4));
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit.class, 4, 2, 3));
        decorator.treesPerChunk = 10;
        decorator.grassPerChunk = mega() ? 7 : 1;
        decorator.deadBushPerChunk = mega() ? 1 : 0;
        decorator.mushroomsPerChunk = mega() ? 3 : 1;
    }

    private boolean mega() {
        return type == Type.MEGA || type == Type.MEGA_SPRUCE;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return VanillaTrees1122.taiga(mega(), type == Type.MEGA_SPRUCE, rand);
    }

    @Override
    public WorldGenerator getRandomWorldGenForGrass(Random rand) {
        return VanillaTrees1122.grass(rand.nextInt(5) > 0);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        if (mega()) VanillaTrees1122.boulders(worldIn, rand, pos);
        VanillaTrees1122.tallFerns(worldIn, rand, pos, DOUBLE_PLANT_GENERATOR);
        super.decorate(worldIn, rand, pos);
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        if (mega()) {
            if (noiseVal > 1.75D) mcc$ground("dirt", 1, "dirt", 0);
            else if (noiseVal > -0.95D) mcc$ground("dirt", 2, "dirt", 0);
            else mcc$ground("grass", 0, "dirt", 0);
        }
        generateBiomeTerrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal);
    }

    public enum Type {
        NORMAL, MEGA, MEGA_SPRUCE
    }
}
