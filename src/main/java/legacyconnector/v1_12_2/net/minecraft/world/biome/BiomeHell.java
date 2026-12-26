package legacyconnector.v1_12_2.net.minecraft.world.biome;

import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityEnderman;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGhast;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMagmaCube;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPigZombie;

/** The nether: its four monsters and no other mobs; the game decorates it elsewhere. */
public class BiomeHell extends Biome {
    /** 1.8's {@code BiomeGenHell(int id)}: unnamed until the mod's setters name it. */
    public BiomeHell(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeHell(BiomeProperties properties) {
        super(properties);
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
        this.spawnableMonsterList.add(new SpawnListEntry(EntityGhast.class, 50, 4, 4));
        this.spawnableMonsterList.add(new SpawnListEntry(EntityPigZombie.class, 100, 4, 4));
        this.spawnableMonsterList.add(new SpawnListEntry(EntityMagmaCube.class, 2, 4, 4));
        this.spawnableMonsterList.add(new SpawnListEntry(EntityEnderman.class, 1, 4, 4));
        this.decorator = new BiomeHellDecorator();
    }
}
