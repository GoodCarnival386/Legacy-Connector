package testmod1710;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenSwamp;

/** Biomes of a 1.7.10 mod. */
public final class Biomes1710 {
    private Biomes1710() {}

    public static class Plain extends BiomeGenBase {
        public Plain(int id) {
            super(id);
        }
    }

    public static class PinkSwamp extends BiomeGenSwamp {
        public PinkSwamp(int id) {
            super(id);
        }

        @Override
        public int getBiomeGrassColor(int x, int y, int z) {
            return 0xFF00FF;
        }
    }

    /** Podzol on top, which the game told from dirt by the ground's metadata. */
    public static class PodzolGround extends BiomeGenBase {
        public PodzolGround(int id) {
            super(id);
            topBlock = Blocks.dirt;
            topBlockMetadata = 2;
        }

        @Override
        public void genTerrainBlocks(World world, Random rand, Block[] blocks, byte[] meta, int x, int z, double noise) {
            genBiomeTerrain(world, rand, blocks, meta, x, z, 3);
        }
    }

    /** Chooses its ground in its surface pass only, as many do, with a pond where x and z are 0. */
    public static class OwnGround extends BiomeGenBase {
        /** The place each call was for, as the pass was given it. */
        public final java.util.List<String> asked = new java.util.ArrayList<>();

        public OwnGround(int id) {
            super(id);
        }

        @Override
        public void genTerrainBlocks(World world, Random rand, Block[] blocks, byte[] meta, int x, int z, double noise) {
            asked.add(x + " " + z);
            topBlock = Blocks.mycelium;
            fillerBlock = Blocks.clay;
            genBiomeTerrain(world, rand, blocks, meta, x, z, 3);
            if ((x & 15) == 0 && (z & 15) == 0) blocks[63] = Blocks.water;
        }
    }

    /** A forest in the game's one's place, built around it: the game's decorator first, then its own. */
    public static class AroundForest extends BiomeGenBase {
        protected final BiomeGenBase inherited;
        public final OreDecorator1710 own = new OreDecorator1710() {
            @Override
            public void genDecorations(BiomeGenBase biome) {
                generateOres();
            }
        };

        public AroundForest(int id, BiomeGenBase inherited) {
            super(id);
            this.inherited = inherited;
            this.biomeName = inherited.biomeName;
        }

        @Override
        public void decorate(World world, Random rand, int x, int z) {
            inherited.theBiomeDecorator.decorateChunk(world, rand, inherited, x, z);
            own.decorateChunk(world, rand, this, x, z);
        }
    }
}
