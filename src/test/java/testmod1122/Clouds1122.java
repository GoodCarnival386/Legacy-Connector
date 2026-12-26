package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityAreaEffectCloud;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityWither;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityArmorStand;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIllusionIllager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityArrow;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityLlamaSpit;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's potion cloud, llama spit, archers and armour stand that add nothing of their own, and a mob that writes down what it is told. */
public final class Clouds1122 {
    private Clouds1122() {}

    public static class Cloud extends EntityAreaEffectCloud {
        public Cloud(World world) {
            super(world);
        }
    }

    public static class Spit extends EntityLlamaSpit {
        public final List<Entity> hits = new ArrayList<>();

        public Spit(World world) {
            super(world);
        }

        @Override
        public void onHit(RayTraceResult result) {
            hits.add(result.entityHit);
            super.onHit(result);
        }
    }

    public static class Illusioner extends EntityIllusionIllager {
        public final List<Float> drawn = new ArrayList<>();

        public Illusioner(World world) {
            super(world);
        }

        @Override
        public EntityArrow createArrowEntity(float distanceFactor) {
            drawn.add(distanceFactor);
            return new legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityTippedArrow(getEntityWorld(), this); // enchantments are not in a test level
        }
    }

    public static class Wither extends EntityWither {
        public Wither(World world) {
            super(world);
        }
    }

    public static class Stand extends EntityArmorStand {
        public Stand(World world) {
            super(world);
        }
    }

    public static class Told extends EntityZombie {
        public final List<String> told = new ArrayList<>();

        public Told(World world) {
            super(world);
        }

        @Override
        public void addPotionEffect(PotionEffect effect) {
            told.add(effect.getDuration() + "x" + effect.getAmplifier());
        }

        @Override
        public boolean canBeHitWithPotion() {
            return true;
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            told.add("hurt " + amount);
            return true;
        }

        @Override
        public void updatePotionMetadata() {
            told.add("metadata");
            super.updatePotionMetadata();
        }

        @Override
        public void updatePotionEffects() {
            told.add("effects");
            super.updatePotionEffects();
        }

        @Override
        public void sendEnterCombat() {
            told.add("fight");
        }

        @Override
        public void sendEndCombat() {
            told.add("peace");
        }
    }
}
