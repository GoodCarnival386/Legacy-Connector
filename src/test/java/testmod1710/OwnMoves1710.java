package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mod classes that answer for their own movement and the tick of their effects. */
public final class OwnMoves1710 {
    private OwnMoves1710() {}

    /** Nothing moves it (a portal, a sentry). */
    public static class Fixed extends EntityCreature {
        public Fixed(World world) {
            super(world);
        }

        @Override
        public void moveEntity(double x, double y, double z) {
        }
    }

    /** Moves half as far as it is told to. */
    public static class Slow extends EntityCreature {
        public int asked;

        public Slow(World world) {
            super(world);
        }

        @Override
        public void moveEntity(double x, double y, double z) {
            asked++;
            super.moveEntity(x * 0.5D, y * 0.5D, z * 0.5D);
        }
    }

    /** No effect lasts or wears off on it. */
    public static class Statue extends EntityCreature {
        public int asked;

        public Statue(World world) {
            super(world);
        }

        @Override
        public void updatePotionEffects() {
            asked++;
        }
    }
}
