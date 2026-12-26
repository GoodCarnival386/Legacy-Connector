package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaTrees1122;

/** The extreme hills: spruces and oaks, llamas, emeralds and silverfish in the stone; bare stone or gravel where the surface noise is high. */
public class BiomeHills extends Biome {
    private final Type type;

    /** 1.8's {@code BiomeGenHills(int id, boolean extraTrees)}. */
    public BiomeHills(int id, boolean extraTrees) {
        this(extraTrees ? Type.EXTRA_TREES : Type.NORMAL, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeHills(Type typeIn, BiomeProperties properties) {
        super(properties);
        this.type = typeIn;
        if (typeIn == Type.EXTRA_TREES) decorator.treesPerChunk = 3;
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama.class, 5, 4, 6));
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return VanillaTrees1122.hills(rand, () -> super.getRandomTreeFeature(rand));
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        super.decorate(worldIn, rand, pos);
        VanillaTrees1122.hillsOres(worldIn, rand, pos);
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        if (type == Type.MUTATED && (noiseVal < -1.0D || noiseVal > 2.0D)) mcc$ground("gravel", 0, "gravel", 0);
        else if (type != Type.EXTRA_TREES && noiseVal > 1.0D) mcc$ground("stone", 0, "stone", 0);
        else mcc$ground("grass", 0, "dirt", 0);
        generateBiomeTerrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal);
    }

    public enum Type {
        NORMAL, EXTRA_TREES, MUTATED
    }
}
