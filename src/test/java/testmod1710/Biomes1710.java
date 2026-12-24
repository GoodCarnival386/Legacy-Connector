package testmod1710;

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
}
