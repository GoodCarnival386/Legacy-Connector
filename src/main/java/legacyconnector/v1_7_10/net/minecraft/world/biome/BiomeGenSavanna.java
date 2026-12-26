package legacyconnector.v1_7_10.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree;

/** The savannas (1.7.10 {@code BiomeGenSavanna}): acacias, a lot of grass and double tall grass, horses. */
public class BiomeGenSavanna extends BiomeGenBase {
    public BiomeGenSavanna(int id) {
        super(id);
        this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse.class, 1, 2, 6));
        this.theBiomeDecorator.treesPerChunk = 1;
        this.theBiomeDecorator.flowersPerChunk = 4;
        this.theBiomeDecorator.grassPerChunk = 20;
    }

    @Override
    public WorldGenAbstractTree func_150567_a(Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.savanna(rand, worldGeneratorTrees);
    }

    @Override
    public BiomeGenBase createMutation() {
        BiomeGenBase m = new Mutated(this.biomeID + 128, this);
        m.temperature = (this.temperature + 1.0F) * 0.5F;
        m.rootHeight = this.rootHeight * 0.5F + 0.3F;
        m.heightVariation = this.heightVariation * 0.5F + 1.2F;
        return m;
    }

    @Override
    public void decorate(World world, Random rand, int chunkX, int chunkZ) {
        if (mcc$own(world)) mcc$doublePlants(world, rand, chunkX, chunkZ, 2, 7);
        super.decorate(world, rand, chunkX, chunkZ);
    }

    /** The shattered savannas: its own decorator numbers, stone and coarse dirt by the surface noise. */
    public static class Mutated extends BiomeGenMutated {
        public Mutated(int id, BiomeGenBase base) {
            super(id, base);
            this.theBiomeDecorator.treesPerChunk = 2;
            this.theBiomeDecorator.flowersPerChunk = 2;
            this.theBiomeDecorator.grassPerChunk = 5;
        }

        @Override
        public void genTerrainBlocks(World world, Random rand, Block[] blocks, byte[] meta, int x, int z, double noise) {
            if (noise > 1.75D) mcc$terrain(world, rand, blocks, meta, x, z, noise, Blocks.stone, 0, Blocks.stone);
            else if (noise > -0.5D) mcc$terrain(world, rand, blocks, meta, x, z, noise, Blocks.dirt, 1, Blocks.dirt);
            else mcc$terrain(world, rand, blocks, meta, x, z, noise, Blocks.grass, 0, Blocks.dirt);
        }

        @Override
        public void decorate(World world, Random rand, int chunkX, int chunkZ) {
            this.theBiomeDecorator.decorateChunk(world, rand, this, chunkX, chunkZ);
        }
    }
}
