package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** The stone beach: bare stone, no animals and nothing growing. */
public class BiomeStoneBeach extends Biome {
    /** 1.8's {@code BiomeGenStoneBeach(int id)}. */
    public BiomeStoneBeach(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeStoneBeach(BiomeProperties properties) {
        super(properties);
        spawnableCreatureList.clear();
        mcc$ground("stone", 0, "stone", 0);
        decorator.treesPerChunk = -999;
        decorator.deadBushPerChunk = 0;
        decorator.reedsPerChunk = 0;
        decorator.cactiPerChunk = 0;
    }
}
