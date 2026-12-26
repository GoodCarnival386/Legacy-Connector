package org.kylebeep.legacyconnector.core.entity;

import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.Vec3;

/**
 * The three acceleration fields of an old fireball. A mod's own keeps them; the game's own has one number and speeds up along its motion, so there
 * they are read as that vector, and written ones turn the motion (at its speed) and set the number.
 */
public final class OldFireball {
    private double x, y, z;

    private static Vec3 push(AbstractHurtingProjectile games) {
        Vec3 motion = games.getDeltaMovement();
        return motion.lengthSqr() < 1.0E-7D ? Vec3.ZERO : motion.normalize().scale(games.accelerationPower);
    }

    public double x(AbstractHurtingProjectile games) {
        return games == null ? x : push(games).x;
    }

    public double y(AbstractHurtingProjectile games) {
        return games == null ? y : push(games).y;
    }

    public double z(AbstractHurtingProjectile games) {
        return games == null ? z : push(games).z;
    }

    public void x(AbstractHurtingProjectile games, double v) {
        known(games);
        x = v;
        apply(games);
    }

    public void y(AbstractHurtingProjectile games, double v) {
        known(games);
        y = v;
        apply(games);
    }

    public void z(AbstractHurtingProjectile games, double v) {
        known(games);
        z = v;
        apply(games);
    }

    /** Before the first write: what the fireball has, so that writing one of the three leaves the others. */
    private void known(AbstractHurtingProjectile games) {
        if (games == null || x != 0.0D || y != 0.0D || z != 0.0D) return;
        Vec3 now = push(games);
        x = now.x;
        y = now.y;
        z = now.z;
    }

    private void apply(AbstractHurtingProjectile games) {
        if (games == null) return;
        Vec3 now = new Vec3(x, y, z);
        double power = now.length();
        games.accelerationPower = power;
        if (power > 0.0D) games.setDeltaMovement(now.scale(Math.max(games.getDeltaMovement().length(), power) / power));
    }
}
