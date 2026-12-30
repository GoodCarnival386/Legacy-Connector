package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityWitherSkull;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's skull that changes nothing, showing what it inherits. */
public final class Skulls1122 {
    public static class Skull extends EntityWitherSkull {
        public Skull(World world) { super(world); }
        public float factor() { return getMotionFactor(); }
        public boolean fiery() { return isFireballFiery(); }
        @Override public void onImpact(legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult result) {}
    }
}
