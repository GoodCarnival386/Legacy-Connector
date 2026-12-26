package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** 1.12.2 vanilla biome class mods extend (its terrain and decoration are the modern game's in modern worlds). */
public class BiomeHell extends Biome {
    /** 1.8's {@code BiomeGenHell(int id)}: unnamed until the mod's setters name it. */
    public BiomeHell(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeHell(BiomeProperties properties) {
        super(properties);
        mcc$ground("netherrack", 0, "netherrack", 0);
        spawnableMonsterList.clear();
        spawnableCreatureList.clear();
        spawnableWaterCreatureList.clear();
        spawnableCaveCreatureList.clear();
        spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGhast.class, 50, 4, 4));
        spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPigZombie.class, 100, 4, 4));
        spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMagmaCube.class, 2, 4, 4));
        spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityEnderman.class, 1, 4, 4));
    }

    /** The nether's biome decoration is the modern game's. */
    @Override
    public void decorate(legacyconnector.v1_12_2.net.minecraft.world.World worldIn, java.util.Random rand, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
    }
}
