package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** 1.12.2 snowy biome (ice plains, ice spikes when {@code superIcy}). */
public class BiomeSnow extends Biome {
    private final boolean superIcy;

    /** 1.8's {@code BiomeGenSnow(int id, boolean superIcy)}. */
    public BiomeSnow(int id, boolean superIcyIn) {
        this(superIcyIn, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSnow(boolean superIcyIn, BiomeProperties properties) {
        super(properties);
        this.superIcy = superIcyIn;
        if (superIcyIn) mcc$ground("snow", 0, null, 0);
        spawnableCreatureList.clear();
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit.class, 10, 2, 3));
        spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPolarBear.class, 1, 1, 2));
        // four of five skeletons are strays
        if (spawnableMonsterList.removeIf(e -> e.entityClass == legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton.class)) {
            spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton.class, 20, 4, 4));
            spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityStray.class, 80, 4, 4));
        }
    }

    @Override
    public float getSpawningChance() {
        return 0.07F;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree getRandomTreeFeature(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaTrees1122.snow();
    }

    @Override
    public void decorate(legacyconnector.v1_12_2.net.minecraft.world.World worldIn, java.util.Random rand, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        if (superIcy) org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaTrees1122.ice(worldIn, rand, pos);
        super.decorate(worldIn, rand, pos);
    }

    public boolean mcc$isSuperIcy() {
        return superIcy;
    }
}
