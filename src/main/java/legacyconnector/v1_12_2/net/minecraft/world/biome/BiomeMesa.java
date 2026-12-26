package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;

/**
 * The mesa: red sand over stained clay, no animals, fixed colours. The coloured bands and the pillars of its terrain are not made here:
 * {@code genTerrainBlocks} lays the top and filler blocks.
 */
public class BiomeMesa extends Biome {
    private final boolean brycePillars;
    private final boolean hasForest;

    /** 1.8's {@code BiomeGenMesa(int id, boolean bryce, boolean forest)}. */
    public BiomeMesa(int id, boolean bryce, boolean forest) {
        this(bryce, forest, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeMesa(boolean brycePillarsIn, boolean hasForestIn, BiomeProperties properties) {
        super(properties);
        this.brycePillars = brycePillarsIn;
        this.hasForest = hasForestIn;
        spawnableCreatureList.clear();
        mcc$ground("sand", 1, "stained_hardened_clay", 0);
        decorator.treesPerChunk = hasForestIn ? 5 : -999;
        decorator.deadBushPerChunk = 20;
        decorator.reedsPerChunk = 3;
        decorator.cactiPerChunk = 5;
        decorator.flowersPerChunk = 0;
    }

    /** Small oaks only. */
    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return TREE_FEATURE;
    }

    /** Fixed colours, without the event. */
    @Override
    public int getGrassColorAtPos(BlockPos pos) {
        return 9470285;
    }

    @Override
    public int getFoliageColorAtPos(BlockPos pos) {
        return 10387789;
    }
}
