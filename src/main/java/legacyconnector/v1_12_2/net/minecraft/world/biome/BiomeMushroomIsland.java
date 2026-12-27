package legacyconnector.v1_12_2.net.minecraft.world.biome;

import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMooshroom;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;

/** The mushroom island: mycelium, mushrooms large and small, mooshrooms and nothing else. */
public class BiomeMushroomIsland extends Biome {
    /** 1.8's {@code BiomeGenMushroomIsland(int id)}: unnamed until the mod's setters name it. */
    public BiomeMushroomIsland(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeMushroomIsland(BiomeProperties properties) {
        super(properties);
        this.decorator.treesPerChunk = -100;
        this.decorator.flowersPerChunk = -100;
        this.decorator.grassPerChunk = -100;
        this.decorator.mushroomsPerChunk = 1;
        this.decorator.bigMushroomsPerChunk = 1;
        this.topBlock = Blocks.MYCELIUM.getDefaultState();
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCreatureList.add(new SpawnListEntry(EntityMooshroom.class, 8, 4, 8));
    }
}
