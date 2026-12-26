package org.kylebeep.legacyconnector.core;

/**
 * Forge posted LivingHurtEvent from damageEntity, which the hurt cooldown guards: a hit no stronger than the last one inside the window
 * posted nothing, a stronger one posted the difference. NeoForge's incoming-damage event comes before the cooldown, with the whole hit.
 */
public final class HurtCooldown {
    private HurtCooldown() {}

    /** Whether the game is still inside the window in which only the excess of a stronger hit counts. */
    public static boolean cooling(int invulnerableTime, boolean bypassesCooldown) {
        return invulnerableTime > 10 && !bypassesCooldown;
    }

    /** The amount the legacy event carries; 0 or less: no event. */
    public static float posted(float amount, boolean cooling, float lastHurt) {
        return cooling ? amount - lastHurt : amount;
    }

    /** The amount the game goes on with, for what the handlers left of the posted one. */
    public static float back(float left, boolean cooling, float lastHurt) {
        return cooling ? lastHurt + Math.max(0.0F, left) : left;
    }
}
