package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mob on the task AI that adds to the game's turn of the body and calls it. */
public class OwnBody1710 extends EntityCreature {
    public OwnBody1710(World world) {
        super(world);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public float func_110146_f(float yaw, float movement) {
        return super.func_110146_f(yaw, movement);
    }
}
