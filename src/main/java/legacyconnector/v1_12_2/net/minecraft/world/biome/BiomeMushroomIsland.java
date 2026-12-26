package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** The mushroom island: mycelium and big mushrooms, only mooshrooms, no monsters. */
public class BiomeMushroomIsland extends Biome {
    /** 1.8's {@code BiomeGenMushroomIsland(int id)}. */
    public BiomeMushroomIsland(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeMushroomIsland(BiomeProperties properties) {
        super(properties);
        decorator.treesPerChunk = -100;
        decorator.flowersPerChunk = -100;
        decorator.grassPerChunk = -100;
        decorator.mushroomsPerChunk = 1;
        decorator.bigMushroomsPerChunk = 1;
        mcc$ground("mycelium", 0, "dirt", 0);
        spawnableMonsterList.clear();
        spawnableCreatureList.clear();
        spawnableWaterCreatureList.clear();
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMooshroom.class, 8, 4, 8));
    }
}
