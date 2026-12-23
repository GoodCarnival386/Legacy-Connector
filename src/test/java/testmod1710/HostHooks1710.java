package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;

/** Mod classes (outside the layer's packages) that answer the hooks of HostHookForwards1710Test and WorldProviderAnswers1710Test themselves. */
public final class HostHooks1710 {
    private HostHooks1710() {}

    /** Says nothing itself. */
    public static class Plain extends EntityCreature {
        public Plain() {
            super((World) null);
        }
    }

    /** A burning ghost: flames, no lead, no pushing, dry in water, deep drops, and it forgives. */
    public static class Ghost extends Plain {
        public int pushes;
        public int attackers;

        @Override
        public boolean canRenderOnFire() {
            return true;
        }

        @Override
        public boolean canRiderInteract() {
            return true;
        }

        @Override
        public String getSplashSound() {
            return "random.explode";
        }

        @Override
        public boolean handleWaterMovement() {
            return false;
        }

        @Override
        public int getMaxSafePointTries() {
            return 77;
        }

        @Override
        public boolean allowLeashing() {
            return false;
        }

        @Override
        public void collideWithNearbyEntities() {
            pushes++;
        }

        @Override
        public void setRevengeTarget(EntityLivingBase attacker) {
            attackers++;
        }
    }

    /** Hurts alike on every difficulty. */
    public static class Fair extends DamageSource {
        public Fair() {
            super("fair");
        }

        @Override
        public boolean isDifficultyScaled() {
            return false;
        }
    }

    /** Hurts more on hard, like a mob's hit. */
    public static class Unfair extends DamageSource {
        public Unfair() {
            super("unfair");
        }

        @Override
        public boolean isDifficultyScaled() {
            return true;
        }
    }

    /** Eternal day over one biome of its own. */
    public static class SunnyProvider extends legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface {
        public BiomeGenBase biome;

        @Override
        public boolean isDaytime() {
            return true;
        }

        @Override
        public BiomeGenBase getBiomeGenForCoords(int x, int z) {
            return x < 0 ? null : biome;
        }
    }

    /** Clouds above the mountains. */
    public static class HighClouds extends legacyconnector.v1_7_10.net.minecraft.world.WorldType {
        public HighClouds() {
            super("high");
        }

        @Override
        public float getCloudHeight() {
            return 200;
        }
    }
}
