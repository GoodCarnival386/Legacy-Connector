package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;

/** The birch forest M: every other birch is a tall one. */
public class BiomeForestMutated extends BiomeForest {
    public BiomeForestMutated(BiomeProperties properties) {
        super(Type.BIRCH, properties);
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return rand.nextBoolean() ? SUPER_BIRCH_TREE : BIRCH_TREE;
    }
}
