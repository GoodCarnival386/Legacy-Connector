package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.entity.MoverType;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Mod classes that answer for their own movement, their glow, their dust and their meals. */
public final class OwnMoves1122 {
    private OwnMoves1122() {}

    /** Nothing moves it (a portal, a sentry). */
    public static class Fixed extends EntityCreature {
        public Fixed(World world) {
            super(world);
        }

        @Override
        public void move(MoverType type, double x, double y, double z) {
        }
    }

    /** Moves half as far as it is told to. */
    public static class Slow extends EntityCreature {
        public int asked;

        public Slow(World world) {
            super(world);
        }

        @Override
        public void move(MoverType type, double x, double y, double z) {
            asked++;
            super.move(type, x * 0.5D, y * 0.5D, z * 0.5D);
        }
    }

    /** Glows, raises no dust, and is healed by what it eats. */
    public static class Eater extends EntityCreature {
        public int meals;
        public int dust;

        public Eater(World world) {
            super(world);
        }

        @Override
        public boolean isGlowing() {
            return true;
        }

        @Override
        public void spawnRunningParticles() {
            dust++;
        }

        @Override
        public void onItemUseFinish() {
            meals++;
            super.onItemUseFinish();
        }
    }
}
