package org.kylebeep.legacyconnector.compat.forestry.genetics;

import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.forestry.api.apiculture.IApiaristTracker;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldSavedData;
import legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage;
import org.kylebeep.legacyconnector.core.WorldStateReset;

/**
 * What each player found out about bees, in the files Forestry kept it in ({@code data/ApiaristTracker.<player>.dat}; {@code common} holds the beekeeping
 * mode), so a world from the old game brings it along. A client of another one's server has them in memory until it leaves.
 */
final class BeeTrackers {
    /** One of those files. */
    static final class Saved extends WorldSavedData {
        final Mutations.Tracker tracker = new Mutations.Tracker(this::markDirty);

        public Saved(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            tracker.decodeFromNBT(tag);
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            tracker.encodeToNBT(tag);
        }
    }

    private final Map<String, Saved> inMemory = new HashMap<>();
    private final Supplier<MapStorage> files;

    /** @param left what else is of the world that was left */
    BeeTrackers(Runnable left) {
        this(left, BeeTrackers::worldFiles);
    }

    BeeTrackers(Runnable left, Supplier<MapStorage> files) {
        this.files = files;
        WorldStateReset.onWorldLeft(() -> {
            synchronized (this) {
                inMemory.clear();
            }
            left.run();
        });
    }

    /** All dimensions share the overworld's; a single player's client asks its own server's, which it was sent in the old game. */
    private static MapStorage worldFiles() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        var overworld = server == null ? null : server.overworld();
        return overworld == null ? null : World.mcc$get$mapStorage(World.mcc$wrap(overworld));
    }

    IApiaristTracker of(GameProfile player) {
        String name = "ApiaristTracker." + (player == null ? "common" : player.getId());
        MapStorage storage = files.get();
        Saved saved;
        if (storage == null) {
            synchronized (this) {
                saved = inMemory.computeIfAbsent(name, Saved::new);
            }
        } else {
            saved = storage.mcc$one(name, () -> {
                if (storage.loadData(Saved.class, name) instanceof Saved known) return known;
                Saved fresh = new Saved(name);
                storage.setData(name, fresh);
                return fresh;
            });
        }
        saved.tracker.player = player;
        return saved.tracker;
    }
}
