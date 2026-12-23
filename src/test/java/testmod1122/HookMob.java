package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;

/** A mod's mob that changes how it moves through water and that beats its wings; made without its constructor. */
public class HookMob extends EntityCreature {
    public HookMob() {
        super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.96F;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return null;
    }

    @Override
    protected boolean makeFlySound() {
        return true;
    }

    @Override
    protected float playFlySound(float distance) {
        return distance + 3.0F;
    }
}
