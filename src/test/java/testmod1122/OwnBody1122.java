package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityBodyHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Mobs that turn their bodies in their own ways. */
public final class OwnBody1122 {
    private OwnBody1122() {}

    /** Its body never turns: the helper does nothing but count. */
    public static class Statue extends EntityCreature {
        public int asked;

        public Statue(World world) {
            super(world);
        }

        @Override
        public EntityBodyHelper createBodyHelper() {
            return new EntityBodyHelper(this) {
                @Override
                public void updateRenderAngles() {
                    asked++;
                }
            };
        }
    }

    /** Adds to the game's turn and calls it. */
    public static class Follower extends EntityCreature {
        public Follower(World world) {
            super(world);
        }

        @Override
        public float updateDistance(float yaw, float distance) {
            return super.updateDistance(yaw, distance);
        }
    }
}
