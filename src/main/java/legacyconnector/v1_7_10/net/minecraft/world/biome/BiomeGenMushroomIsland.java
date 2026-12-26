package legacyconnector.v1_7_10.net.minecraft.world.biome;

/** The mushroom island: only mooshrooms, no monsters. */
public class BiomeGenMushroomIsland extends BiomeGenBase {
    public BiomeGenMushroomIsland(int id) {
        super(id);
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom.class, 8, 4, 8));
        this.theBiomeDecorator.treesPerChunk = -100;
        this.theBiomeDecorator.flowersPerChunk = -100;
        this.theBiomeDecorator.grassPerChunk = -100;
        this.theBiomeDecorator.mushroomsPerChunk = 1;
        this.theBiomeDecorator.bigMushroomsPerChunk = 1;
        this.topBlock = legacyconnector.v1_7_10.net.minecraft.init.Blocks.mycelium;
    }
}
