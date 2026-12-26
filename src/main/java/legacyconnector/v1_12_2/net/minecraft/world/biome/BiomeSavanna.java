package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenAbstractTree;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenSavannaTree;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.TerrainGen;

/** The savannas: acacias, much grass, horses and donkeys, llamas on the plateau. */
public class BiomeSavanna extends Biome {
    private static final WorldGenSavannaTree SAVANNA_TREE = new WorldGenSavannaTree(false);

    /** 1.8's {@code BiomeGenSavanna(int id)}: unnamed until the mod's setters name it. */
    public BiomeSavanna(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSavanna(BiomeProperties properties) {
        super(properties);
        this.spawnableCreatureList.add(new SpawnListEntry(EntityHorse.class, 1, 2, 6));
        this.spawnableCreatureList.add(new SpawnListEntry(EntityDonkey.class, 1, 1, 1));
        if (getBaseHeight() > 1.1F) this.spawnableCreatureList.add(new SpawnListEntry(EntityLlama.class, 8, 4, 4));
        this.decorator.treesPerChunk = 1;
        this.decorator.flowersPerChunk = 4;
        this.decorator.grassPerChunk = 20;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random rand) {
        return rand.nextInt(5) > 0 ? SAVANNA_TREE : TREE_FEATURE;
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos) {
        DOUBLE_PLANT_GENERATOR.setPlantType(BlockDoublePlant.EnumPlantType.GRASS);
        if (TerrainGen.decorate(worldIn, rand, new ChunkPos(pos), Decorate.EventType.GRASS)) mcc$doublePlants(worldIn, rand, pos, 7);
        super.decorate(worldIn, rand, pos);
    }

    @Override
    public Class<? extends Biome> getBiomeClass() {
        return BiomeSavanna.class;
    }
}
