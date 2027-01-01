package org.kylebeep.legacyconnector.v1_7_10.client;

/**
 * How much of a legacy mod's {@code eyeHeight} change one of the game's cameras holds. The camera follows the eye softly: each tick it goes half of
 * what is left ({@code Camera.tick}) and a frame lies between two ticks. A change taken off in full while the camera held a part of it left the
 * view beside the mod's own height, by a step at every tick, for as long as the mod moved the eye. The change goes the same way here.
 */
public final class EasedEye {
    /** A camera that keeps its {@link EasedEye}. */
    public interface Holder {
        EasedEye legacyconnector$easedEye();
    }

    private float old, now;
    private boolean ticked;

    /** With each {@code Camera.tick}: {@code change} is what the eye height the camera read there holds of the mod's. */
    public void tick(float change) {
        ticked = true;
        old = now;
        now += (change - now) * 0.5F;
    }

    /** What the camera holds in a frame; all of {@code change} in a camera that never ticked, which was put at the eye itself. */
    public float held(float partialTick, float change) {
        return ticked ? net.minecraft.util.Mth.lerp(partialTick, old, now) : change;
    }
}
