package legacyconnector.v1_12_2.net.minecraft.world.biome;

import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityEnderman;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;

/** The end: dirt on dirt, endermen, a black sky and its own decorator. */
public class BiomeEnd extends Biome {
    /** 1.8's {@code BiomeGenEnd(int id)}: unnamed until the mod's setters name it. */
    public BiomeEnd(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeEnd(BiomeProperties properties) {
        super(properties);
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
        this.spawnableMonsterList.add(new SpawnListEntry(EntityEnderman.class, 10, 4, 4));
        this.topBlock = Blocks.DIRT.getDefaultState();
        this.fillerBlock = Blocks.DIRT.getDefaultState();
        this.decorator = new BiomeEndDecorator();
    }

    @Override
    public int getSkyColorByTemp(float currentTemperature) {
        return 0;
    }
}
