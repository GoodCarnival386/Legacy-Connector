package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityHusk;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenDesertWells;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenFossils;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The desert: sand, no trees, dead bushes, reeds and cacti, rabbits and husks, rare wells and fossils. */
public class BiomeDesert extends Biome {
    /** 1.8's {@code BiomeGenDesert(int id)}: unnamed until the mod's setters name it. */
    public BiomeDesert(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeDesert(BiomeProperties properties) {
        super(properties);
        this.spawnableCreatureList.clear();
        this.topBlock = Blocks.SAND.getDefaultState();
        this.fillerBlock = Blocks.SAND.getDefaultState();
        this.decorator.treesPerChunk = -999;
        this.decorator.deadBushPerChunk = 2;
        this.decorator.reedsPerChunk = 50;
        this.decorator.cactiPerChunk = 10;
        this.spawnableCreatureList.add(new SpawnListEntry(EntityRabbit.class, 4, 2, 3));
        this.spawnableMonsterList.removeIf(e -> e.entityClass == EntityZombie.class || e.entityClass == EntityZombieVillager.class);
        this.spawnableMonsterList.add(new SpawnListEntry(EntityZombie.class, 19, 4, 4));
        this.spawnableMonsterList.add(new SpawnListEntry(EntityZombieVillager.class, 1, 1, 1));
        this.spawnableMonsterList.add(new SpawnListEntry(EntityHusk.class, 80, 4, 4));
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        super.decorate(worldIn, rand, pos);
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.DESERT_WELL) && rand.nextInt(1000) == 0) {
            int x = rand.nextInt(16) + 8;
            int z = rand.nextInt(16) + 8;
            new WorldGenDesertWells().generate(worldIn, rand, worldIn.getHeight(pos.add(x, 0, z)).up());
        }
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.FOSSIL) && rand.nextInt(64) == 0) new WorldGenFossils().generate(worldIn, rand, pos);
    }
}
