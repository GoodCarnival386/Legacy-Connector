package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaTrees1122;

/** The birch forest with tall birches. */
public class BiomeForestMutated extends BiomeForest {
    public BiomeForestMutated(BiomeProperties properties) {
        super(BiomeForest.Type.BIRCH, properties);
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return VanillaTrees1122.birch(rand.nextBoolean());
    }
}
