package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mod mobs that differ in the distance they are drawn at. */
public final class FarSeen1710 {
    private FarSeen1710() {}

    public static class Plain extends EntityCreature {
        public Plain(World world) {
            super(world);
        }
    }

    /** Drawn from ten times as far, as the game's arrows are. */
    public static class Far extends EntityCreature {
        public Far(World world) {
            super(world);
            renderDistanceWeight = 10.0D;
        }
    }

    /** Only drawn close by. */
    public static class Near extends EntityCreature {
        public Near(World world) {
            super(world);
            renderDistanceWeight = 0.25D;
        }
    }
}
