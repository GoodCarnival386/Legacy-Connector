package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPolarBear;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySkeleton;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityStray;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenIcePath;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenIceSpike;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenTaiga2;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The ice plains and mountains: spruces, polar bears, rabbits and strays; ice spikes and snow blocks when {@code superIcy}. */
public class BiomeSnow extends Biome {
    private final boolean superIcy;
    private final WorldGenIceSpike iceSpike = new WorldGenIceSpike();
    private final WorldGenIcePath icePatch = new WorldGenIcePath(4);

    /** 1.8's {@code BiomeGenSnow(int id, boolean superIcyIn)}: unnamed until the mod's setters name it. */
    public BiomeSnow(int id, boolean superIcyIn) {
        this(superIcyIn, new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSnow(boolean superIcyIn, BiomeProperties properties) {
        super(properties);
        this.superIcy = superIcyIn;
        if (superIcyIn) this.topBlock = Blocks.SNOW.getDefaultState();
        this.spawnableCreatureList.clear();
        this.spawnableCreatureList.add(new SpawnListEntry(EntityRabbit.class, 10, 2, 3));
        this.spawnableCreatureList.add(new SpawnListEntry(EntityPolarBear.class, 1, 1, 2));
        this.spawnableMonsterList.removeIf(e -> e.entityClass == EntitySkeleton.class);
        this.spawnableMonsterList.add(new SpawnListEntry(EntitySkeleton.class, 20, 4, 4));
        this.spawnableMonsterList.add(new SpawnListEntry(EntityStray.class, 80, 4, 4));
    }

    public boolean mcc$isSuperIcy() {
        return superIcy;
    }

    @Override
    public float getSpawningChance() {
        return 0.07F;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return new WorldGenTaiga2(false);
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        if (superIcy && TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.ICE)) {
            for (int i = 0; i < 3; ++i) {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                iceSpike.generate(worldIn, rand, worldIn.getHeight(pos.add(x, 0, z)));
            }
            for (int i = 0; i < 2; ++i) {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                icePatch.generate(worldIn, rand, worldIn.getHeight(pos.add(x, 0, z)));
            }
        }
        super.decorate(worldIn, rand, pos);
    }
}
