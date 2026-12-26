package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * How a blow pushed a mob up to 1.12.2 ({@code EntityLivingBase.knockBack}, read in the bytecode of each version). The resistance is the chance to stand
 * the blow and does not weaken the ones that get through; the modern game scales every push by it. Up to 1.8.9 a mob in the air was lifted like one on
 * the ground, from 1.9 on only the latter is.
 */
public final class LegacyKnockback {
    private LegacyKnockback() {}

    /** Whether the mob stands a blow; {@code roll} is a random number from 0 to below 1. */
    public static boolean stands(double roll, double resistance) {
        return roll < resistance;
    }

    /**
     * The strength to hand to the modern {@code knockback}, which takes {@code 1 - resistance} of it: nothing for a mob that stands the blow, else as much as
     * comes out whole.
     */
    public static float chance(float strength, double resistance, double roll) {
        if (resistance <= 0.0D) return strength;
        return stands(roll, resistance) ? 0.0F : (float) (strength / (1.0D - resistance));
    }

    /** Whether a jar of this version (empty: not one of the in-place pipeline's older ones) has the chance: 1.13 to 1.15.2, by the bytecode of 1.13.2 to 1.15.2. */
    public static boolean byChance(String sourceVersion) {
        return sourceVersion.startsWith("1.13") || sourceVersion.startsWith("1.14") || sourceVersion.startsWith("1.15");
    }

    /** Mobs of mods for 1.13 to 1.15.2 keep the game's class, so their chance is rolled here, after every mod has had its say on the push. */
    public static void onKnockBack(LivingKnockBackEvent event) {
        LivingEntity mob = event.getEntity();
        double resistance = mob.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (resistance <= 0.0D || !byChance(LegacyCallers.sourceVersion(mob.getClass()))) return;
        event.setStrength(chance(event.getStrength(), resistance, mob.getRandom().nextDouble()));
    }

    /** The motion after a blow that gets through; {@code x} and {@code z} point from the mob to where the blow comes from. */
    public static Vec3 knocked(Vec3 motion, double strength, double x, double z, boolean lifted) {
        double length = Math.sqrt(x * x + z * z);
        return new Vec3(motion.x / 2.0D - x / length * strength, lifted ? Math.min(0.4D, motion.y / 2.0D + strength) : motion.y,
                motion.z / 2.0D - z / length * strength);
    }

    /** The motion after the extra push of a sprinting attacker or of the enchantment up to 1.8.9 ({@code addVelocity}): nothing resists it. */
    public static Vec3 shoved(Vec3 motion, double strength, double x, double z) {
        double length = Math.sqrt(x * x + z * z);
        return length < 1.0E-5D ? motion : motion.add(-x / length * strength, 0.1D, -z / length * strength);
    }

    /** {@code knockBack}: {@code liftedInAir} up to 1.8.9. */
    public static void knock(LivingEntity mob, double strength, double x, double z, boolean liftedInAir) {
        var event = CommonHooks.onLivingKnockBack(mob, (float) strength, x, z);
        if (event.isCanceled() || event.getStrength() <= 0.0F || stands(mob.getRandom().nextDouble(), mob.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))) return;
        x = event.getRatioX();
        z = event.getRatioZ();
        while (x * x + z * z < 1.0E-4D) {
            x = (Math.random() - Math.random()) * 0.01D;
            z = (Math.random() - Math.random()) * 0.01D;
        }
        mob.hasImpulse = true;
        mob.setDeltaMovement(knocked(mob.getDeltaMovement(), event.getStrength(), x, z, liftedInAir || mob.onGround()));
    }

    /** The extra push up to 1.8.9. */
    public static void shove(LivingEntity mob, double strength, double x, double z) {
        var event = CommonHooks.onLivingKnockBack(mob, (float) strength, x, z);
        if (event.isCanceled()) return;
        mob.hasImpulse = true;
        mob.setDeltaMovement(shoved(mob.getDeltaMovement(), event.getStrength(), event.getRatioX(), event.getRatioZ()));
    }
}
