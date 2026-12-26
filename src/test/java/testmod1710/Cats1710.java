package testmod1710;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathNavigate;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProviderEnd;

/** A mod's cat in a world of a few blocks, and a mod's dimension like the End. */
public final class Cats1710 {
    private Cats1710() {}

    /** It takes every chance, and writes down where it walks. */
    public static class Cat extends EntityOcelot {
        public World land;
        public final List<String> walks = new ArrayList<>();
        private PathNavigate paths;

        public Cat(World world) {
            super(world);
        }

        @Override public World mcc$world() { return land != null ? land : super.mcc$world(); }

        @Override public Random getRNG() {
            return new Random() {
                @Override protected int next(int bits) { return 0; }
            };
        }

        @Override public PathNavigate getNavigator() {
            if (land == null) return super.getNavigator();
            if (paths == null) paths = new PathNavigate(this, land) {
                @Override public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
                    walks.add(x + " " + y + " " + z + " " + speed);
                    return true;
                }
            };
            return paths;
        }
    }

    /** A dimension that leaves its terrain to the End's class. */
    public static class EndLike extends WorldProviderEnd {
    }

    public static class Seeded extends GridWorld1710 {
        @Override public long getSeed() { return 42L; }
        @Override public boolean isAirBlock(int x, int y, int z) { return getBlock(x, y, z) == legacyconnector.v1_7_10.net.minecraft.init.Blocks.air; }
    }
}
