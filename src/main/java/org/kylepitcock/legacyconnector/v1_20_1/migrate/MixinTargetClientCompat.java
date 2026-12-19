package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.DeltaTracker;

/**
 * Client helpers of {@code mixin-targets.tsv} ({@code rewrap} flags of client targets): kept out of {@link MixinTargetCompat}, which dedicated servers
 * load, because a helper that makes a client type would fail that class there.
 */
public final class MixinTargetClientCompat {
    private MixinTargetClientCompat() {}

    /**
     * The tracker carrying a partial tick a mixin replaced ({@code rewrap} rows): 1.16-1.20 passed the frame's partial tick as one {@code float} that
     * every later use got, 1.21.1 passes the tracker on. The tracker itself while the value is unchanged; otherwise one whose partial tick is the
     * replaced value (either kind, as the old parameter was the only one) and whose tick deltas are the frame's (old screens got the delta, not the
     * partial tick).
     */
    public static DeltaTracker withPartialTick(DeltaTracker tracker, float partialTick) {
        if (Float.floatToIntBits(partialTick) == Float.floatToIntBits(MixinTargetCompat.partialTick(tracker))) return tracker;
        return new DeltaTracker() {
            @Override
            public float getGameTimeDeltaTicks() {
                return tracker.getGameTimeDeltaTicks();
            }

            @Override
            public float getGameTimeDeltaPartialTick(boolean runsNormally) {
                return partialTick;
            }

            @Override
            public float getRealtimeDeltaTicks() {
                return tracker.getRealtimeDeltaTicks();
            }
        };
    }

    /** 1.20.1 {@code ClientLevel.addPlayer(id, player)} is 1.21.1's {@code addEntity(entity)} for a player: its handlers run for players only. */
    public static boolean isClientPlayer(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.client.player.AbstractClientPlayer;
    }

    public static net.minecraft.client.player.AbstractClientPlayer clientPlayerOf(net.minecraft.world.entity.Entity entity) {
        return (net.minecraft.client.player.AbstractClientPlayer) entity;
    }
}
