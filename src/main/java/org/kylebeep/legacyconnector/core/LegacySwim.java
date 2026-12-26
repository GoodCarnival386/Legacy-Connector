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

    /**
     * One tick of sinking for a mob the modern game moves through water: where the old game no longer counted it as in the water, it fell as in the air.
     * The old game asked once a tick, before the mob moved; this runs after the move, so it takes the height the tick began at, as the water's height does.
     */
    public static double sunk(LivingEntity mob, double motionY, double gravity) {
        return wet(mob.yo, mob.getFluidTypeHeight(NeoForgeMod.WATER_TYPE.value())) ? sunk(motionY, gravity) : fallen(motionY, gravity);
    }

    /** The air's step in place of the water's; {@code motionY} already has the water's drag of 0.8. */
    static double fallen(double motionY, double gravity) {
        return (motionY / 0.8D - gravity) * 0.98D;
    }

    /** The motion after one tick of wanting up; the attribute is 1 unless a modern mod or effect changes it. */
    public static double risen(double motionY, double swimSpeed) {
        return motionY + RISE * swimSpeed;
    }

    /**
     * Whether an old mob in water still swam up: {@code Entity.handleWaterMovement} looked for a block of water in the box without its lowest 0.4 (and 0.001),
     * so a floating mob stayed a little deeper than the modern one, which counts as in the water to its feet. The whole block counted, not its surface.
     */
    public static boolean wet(double feet, double waterHeight) {
        return Math.ceil(feet + waterHeight - 1.0E-6D) > feet + 0.401D;
    }

    /** One tick of wanting up in a liquid. */
    public static void rise(LivingEntity mob, FluidType type) {
        if (type == NeoForgeMod.WATER_TYPE.value() && !wet(mob.getY(), mob.getFluidTypeHeight(type))) return;
        double speed = type == NeoForgeMod.WATER_TYPE.value() ? mob.getAttributeValue(NeoForgeMod.SWIM_SPEED) : 1.0D;
        var motion = mob.getDeltaMovement();
        mob.setDeltaMovement(motion.x, risen(motion.y, speed), motion.z);
    }
}
