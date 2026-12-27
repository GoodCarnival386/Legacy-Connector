package org.kylebeep.legacyconnector.core;

/**
 * The tilt of a player's view while falling and climbing ({@code cameraPitch} and {@code prevCameraPitch} up to 1.12.2), which the modern player no
 * longer keeps. Mods read the pair every frame to sway the hand and models of their own. It follows the speed upwards, a step per tick, and is worked
 * out when it is asked for: the ticks since the last question are made up for with the speed of now.
 */
public final class CameraPitch {
    /** After so many ticks nothing is left of an older value (a fifth of the difference stays per tick). */
    private static final int ENOUGH = 20;

    private float now;
    private float before;
    private int tick = Integer.MIN_VALUE;

    /** Brings the value to the tick: {@code level} on the ground and for the dead, where it goes back to 0. */
    public void at(int current, double motionY, boolean level) {
        if (tick == Integer.MIN_VALUE || current < tick) { // the first question, or a new life
            tick = current;
            return;
        }
        float target = level ? 0.0F : (float) (Math.atan(-motionY * 0.2D) * 15.0D);
        for (int steps = Math.min(current - tick, ENOUGH); steps > 0; steps--) {
            before = now;
            now += (target - now) * 0.8F;
        }
        tick = current;
    }

    public float now() {
        return now;
    }

    public float before() {
        return before;
    }

    public void now(float value) {
        now = value;
    }

    public void before(float value) {
        before = value;
    }
}
