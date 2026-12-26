package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * How a mob moved up in a liquid up to 1.12.2: each tick it wants up (its jump flag, set by the swimming task most of the time) adds 0.04 to its motion,
 * whatever its navigation is. The modern {@code Mob} adds 0.3 when its navigation cannot float, which a swimmer's cannot: a mob that dives by itself
 * was thrown back to the surface.
 */
public final class LegacySwim {
    /** {@code motionY += 0.04} in EntityLivingBase (1.12.2: {@code handleJumpWater}, {@code handleJumpLava}). */
    public static final double RISE = 0.03999999910593033D;

    private LegacySwim() {}

    /**
     * The motion after one tick of sinking in water: the old travel took 0.02 away, a quarter of a mob's gravity, the modern one takes a sixteenth and lets a
     * slow mob hover. No gravity, no sinking.
     */
    public static double sunk(double motionY, double gravity) {
        return motionY - gravity / 4.0D;
    }

    /** The motion after one tick of wanting up; the attribute is 1 unless a modern mod or effect changes it. */
    public static double risen(double motionY, double swimSpeed) {
        return motionY + RISE * swimSpeed;
    }

    /** One tick of wanting up in a liquid. */
    public static void rise(LivingEntity mob, FluidType type) {
        double speed = type == NeoForgeMod.WATER_TYPE.value() ? mob.getAttributeValue(NeoForgeMod.SWIM_SPEED) : 1.0D;
        var motion = mob.getDeltaMovement();
        mob.setDeltaMovement(motion.x, risen(motion.y, speed), motion.z);
    }
}
