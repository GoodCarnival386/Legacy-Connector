package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityMoveHelper;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Mobs of a mod that walk by the move helper, each running it another way. */
public final class Walkers1710 {
    private Walkers1710() {}

    /** Leaves its helper to the game. */
    public static class Walker extends EntityMob {
        public int runs;

        public Walker(World world) {
            super(world);
        }

        @Override
        public boolean isAIEnabled() {
            return true;
        }
    }

    /** Runs the game's helper in an AI of its own. */
    public static class Driver extends Walker {
        public Driver(World world) {
            super(world);
        }

        @Override
        public void updateAITasks() {
            runs++;
            getMoveHelper().onUpdateMoveHelper();
        }
    }

    /** Has a helper class that counts and hands on to the game's. */
    public static class WithOwnHelper extends Walker {
        public WithOwnHelper(World world) {
            super(world);
            moveHelper = new EntityMoveHelper(this) {
                @Override
                public void onUpdateMoveHelper() {
                    runs++;
                    super.onUpdateMoveHelper();
                }
            };
        }
    }
}
