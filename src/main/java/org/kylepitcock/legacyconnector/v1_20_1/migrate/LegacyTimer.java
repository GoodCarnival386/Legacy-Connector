package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Minecraft 1.20.1's {@code net.minecraft.client.Timer} (1.21 replaced it with {@code DeltaTracker.Timer}, a different shape): a translated mod that runs
 * its own clock (a preview level ticking beside the game) gets the old class back, same fields and arithmetic.
 */
public class LegacyTimer {
    public float partialTick;
    public float tickDelta;
    private long lastMs;
    private final float msPerTick;

    public LegacyTimer(float ticksPerSecond, long now) {
        this.msPerTick = 1000.0F / ticksPerSecond;
        this.lastMs = now;
    }

    /** The whole ticks that passed since the last call; the rest stays in {@link #partialTick}. */
    public int advanceTime(long now) {
        this.tickDelta = (float) (now - this.lastMs) / this.msPerTick;
        this.lastMs = now;
        this.partialTick += this.tickDelta;
        int ticks = (int) this.partialTick;
        this.partialTick -= (float) ticks;
        return ticks;
    }
}
