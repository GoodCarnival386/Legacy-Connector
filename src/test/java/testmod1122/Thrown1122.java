package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityFireball;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityThrowable;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's fireball and thrown thing, neither with a renderer. */
public final class Thrown1122 {
    public static class Ball extends EntityFireball {
        public Ball(World world) {
            super(world);
        }

        @Override
        public void onImpact(RayTraceResult result) {}
    }

    public static class Letter extends EntityThrowable {
        public Letter(World world) {
            super(world);
        }

        @Override
        public void onImpact(RayTraceResult result) {}
    }
}
