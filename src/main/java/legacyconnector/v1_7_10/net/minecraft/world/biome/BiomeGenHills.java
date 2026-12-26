package legacyconnector.v1_7_10.net.minecraft.world.biome;

/** The extreme hills; {@code trees}: the edge and the hills+ with a few more trees. */
public class BiomeGenHills extends BiomeGenBase {
    /** 1.6.4 and older. */
    public BiomeGenHills(int id) {
        this(id, false);
    }

    public BiomeGenHills(int id, boolean trees) {
        super(id);
        if (trees) this.theBiomeDecorator.treesPerChunk = 3;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.hills(rand, worldGeneratorTrees, worldGeneratorBigTree);
    }
}
