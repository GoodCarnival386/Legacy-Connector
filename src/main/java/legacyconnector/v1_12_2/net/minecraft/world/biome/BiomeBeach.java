package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** The beaches: sand over sand, no animals and nothing growing. */
public class BiomeBeach extends Biome {
    /** 1.8's {@code BiomeGenBeach(int id)}. */
    public BiomeBeach(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeBeach(BiomeProperties properties) {
        super(properties);
        spawnableCreatureList.clear();
        mcc$ground("sand", 0, "sand", 0);
        decorator.treesPerChunk = -999;
        decorator.deadBushPerChunk = 0;
        decorator.reedsPerChunk = 0;
        decorator.cactiPerChunk = 0;
    }
}
