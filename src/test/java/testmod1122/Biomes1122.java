package testmod1122;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeSwamp;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;

/** Biomes of a 1.12.2 mod. */
public final class Biomes1122 {
    private Biomes1122() {}

    public static class Plain extends Biome {
        public Plain(float temperature, float rainfall) {
            super(new BiomeProperties("Plain").setTemperature(temperature).setRainfall(rainfall));
        }
    }

    /** Chooses its ground in its surface pass only, as many do: clay in the one place whose x is 5 and z is 2, mycelium elsewhere. */
    public static class OwnGround extends Biome {
        /** The place each call was for, as the pass was given it. */
        public final java.util.List<String> asked = new java.util.ArrayList<>();

        public OwnGround() {
            super(new BiomeProperties("Own Ground"));
        }

        @Override
        public void genTerrainBlocks(World world, Random rand, ChunkPrimer primer, int x, int z, double noise) {
            asked.add(x + " " + z);
            int px = z & 15, pz = x & 15; // the game's own order
            for (int y = 255; y > 5; y--) {
                if (primer.getBlockState(px, y, pz).getBlock() != Blocks.STONE) continue;
                primer.setBlockState(px, y, pz, (px == 5 && pz == 2 ? Blocks.CLAY : Blocks.MYCELIUM).getDefaultState());
                return;
            }
        }
    }

    public static class PinkSwamp extends BiomeSwamp {
        public PinkSwamp() {
            super(new BiomeProperties("Pink"));
        }

        @Override
        public int getGrassColorAtPos(BlockPos pos) {
            return 0xFF00FF;
        }
    }
}
