package org.kylepitcock.legacyconnector.core;

/**
 * Whether a legacy handler of {@code MobEffect.applyEffectTick} cancelled the tick being run. 1.20.1 ran poison, wither, regeneration, hunger, saturation
 * and instant health / damage in that base method, where a mod's injection could cancel them; 1.21.1 moved each into an override that does not call the
 * base. {@code MobEffectBaseTickMixin} runs the base method (and so the legacy handlers on it) at the head of those overrides and skips the effect's own
 * action when a handler cancelled (the mark is set by the moved handler's {@code voidCancel} helper).
 */
public final class LegacyEffectTicks {
    private static final ThreadLocal<boolean[]> CANCELLED = ThreadLocal.withInitial(() -> new boolean[1]);

    private LegacyEffectTicks() {}

    /** Clears the mark before the base method runs. */
    public static void begin() {
        CANCELLED.get()[0] = false;
    }

    /** A legacy handler cancelled the tick. */
    public static void cancelled() {
        CANCELLED.get()[0] = true;
    }

    /** Whether a legacy handler cancelled since {@link #begin}; clears the mark. */
    public static boolean end() {
        boolean[] c = CANCELLED.get();
        boolean was = c[0];
        c[0] = false;
        return was;
    }
}
