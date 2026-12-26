package legacyconnector.v1_7_10.net.minecraft.world.biome;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;

/** The ice plains and ice mountains; {@code spikes}: the ice spikes, snow blocks on top. No animals. */
public class BiomeGenSnow extends BiomeGenBase {
    private final boolean field_150615_aC;

    /** 1.6.4 and older. */
    public BiomeGenSnow(int id) {
        this(id, false);
    }

    public BiomeGenSnow(int id, boolean spikes) {
        super(id);
        this.field_150615_aC = spikes;
        if (spikes) this.topBlock = Blocks.snow;
        this.spawnableCreatureList.clear();
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.snow();
    }
}
