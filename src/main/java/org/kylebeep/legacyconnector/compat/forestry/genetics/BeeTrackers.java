package org.kylebeep.legacyconnector.compat.forestry.genetics;

import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.forestry.api.apiculture.IApiaristTracker;
import org.kylebeep.legacyconnector.core.WorldStateReset;

/** What each player found out about bees. Forestry kept it in the files of the world, so it is forgotten with the world: the next one starts with its own. */
final class BeeTrackers {
    private final Map<GameProfile, IApiaristTracker> byPlayer = new HashMap<>();

    /** @param left what else is of the world that was left */
    BeeTrackers(Runnable left) {
        WorldStateReset.onWorldLeft(() -> {
            synchronized (this) {
                byPlayer.clear();
            }
            left.run();
        });
    }

    synchronized IApiaristTracker of(GameProfile player) {
        return byPlayer.computeIfAbsent(player == null ? Mutations.Tracker.COMMON : player, p -> new Mutations.Tracker());
    }
}
