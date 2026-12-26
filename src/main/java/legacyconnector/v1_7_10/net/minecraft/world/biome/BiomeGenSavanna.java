package legacyconnector.v1_7_10.net.minecraft.world.biome;

/** The savannas: acacias, a lot of grass, horses. */
public class BiomeGenSavanna extends BiomeGenBase {
    public BiomeGenSavanna(int id) {
        super(id);
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse.class, 1, 2, 6));
        this.theBiomeDecorator.treesPerChunk = 1;
        this.theBiomeDecorator.flowersPerChunk = 4;
        this.theBiomeDecorator.grassPerChunk = 20;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.savanna(rand, worldGeneratorTrees);
    }
}
