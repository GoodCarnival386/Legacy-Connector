package legacyconnector.v1_12_2.net.minecraft.world.biome;

import legacyconnector.v1_12_2.net.minecraft.init.Blocks;

/** The beaches: sand over sand, no trees or animals. */
public class BiomeBeach extends Biome {
    /** 1.8's {@code BiomeGenBeach(int id)}: unnamed until the mod's setters name it. */
    public BiomeBeach(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeBeach(BiomeProperties properties) {
        super(properties);
        this.spawnableCreatureList.clear();
        this.topBlock = Blocks.SAND.getDefaultState();
        this.fillerBlock = Blocks.SAND.getDefaultState();
        this.decorator.treesPerChunk = -999;
        this.decorator.deadBushPerChunk = 0;
        this.decorator.reedsPerChunk = 0;
        this.decorator.cactiPerChunk = 0;
    }
}
