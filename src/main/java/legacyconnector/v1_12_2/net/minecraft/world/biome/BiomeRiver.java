package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** The rivers: no land animals. */
public class BiomeRiver extends Biome {
    /** 1.8's {@code BiomeGenRiver(int id)}. */
    public BiomeRiver(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeRiver(BiomeProperties properties) {
        super(properties);
        spawnableCreatureList.clear();
    }
}
