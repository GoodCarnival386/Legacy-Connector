package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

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
