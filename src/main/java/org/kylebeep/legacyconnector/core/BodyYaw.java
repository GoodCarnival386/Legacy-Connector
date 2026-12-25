package org.kylebeep.legacyconnector.core;

/**
 * The body yaw of a player or another entity that turns its body the common way ({@code LivingEntity.tickHeadTurn}). Until 1.20.1 the game set it to the look yaw
 * minus the angle between the two, so {@code yaw - bodyYaw} was that angle and mods subtract the fields as they are (a model's gun that follows the
 * look). 1.21.1 only adds wrapped steps to it: after a login at yaw 200 the body stays at -160, a whole turn away. The game reads the angle wrapped.
 */
public final class BodyYaw {
    private BodyYaw() {}

    /** The same direction as {@code body}, at most half a turn from {@code yaw}. */
    public static float near(float body, float yaw) {
        int turns = Math.round((yaw - body) / 360.0F);
        return turns == 0 ? body : body + turns * 360.0F;
    }
}
