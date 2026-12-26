package legacyconnector.v1_7_10.net.minecraft.world.biome;

/** The Nether (1.7.10 {@code BiomeGenHell}): ghasts, zombie pigmen and magma cubes, nothing else. */
public class BiomeGenHell extends BiomeGenBase {
    public BiomeGenHell(int id) {
        super(id);
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
        this.spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGhast.class, 50, 4, 4));
        this.spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityPigZombie.class, 100, 4, 4));
        this.spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityMagmaCube.class, 1, 4, 4));
    }
}
