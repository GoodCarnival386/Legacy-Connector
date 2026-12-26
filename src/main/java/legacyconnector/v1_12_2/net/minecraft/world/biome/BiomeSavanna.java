package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** 1.12.2 vanilla biome class mods extend (its terrain and decoration are the modern game's in modern worlds). */
public class BiomeSavanna extends Biome {
    /** 1.8's {@code BiomeGenSavanna(int id)}. */
    public BiomeSavanna(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSavanna(BiomeProperties properties) {
        super(properties);
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse.class, 1, 2, 6));
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey.class, 1, 1, 1));
        if (getBaseHeight() > 1.1F) spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama.class, 8, 4, 4));
        decorator.treesPerChunk = 1;
        decorator.flowersPerChunk = 4;
        decorator.grassPerChunk = 20;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree getRandomTreeFeature(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaTrees1122.savanna(rand, TREE_FEATURE);
    }
}
