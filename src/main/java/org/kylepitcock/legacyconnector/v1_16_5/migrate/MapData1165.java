package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.16's {@code MapData} as a base class. 1.17 made the map's constructor private and its centre, scale and flags final, so a mod's own map data
 * ({@code class X extends MapData { X(String name) { super(name); } }}) and its {@code setOrigin}/{@code load} had nothing to call. The layer's access
 * transformer opens the constructor and drops {@code final} from those fields (as 1.16 had them), so the 1.16 calls run on the 1.21.1 class itself:
 * the mod's subclass is still a {@code MapItemSavedData}, kept by name in the level's data storage like any 1.16 saved data ({@link Saved1165}).
 */
public final class MapData1165 {
    private MapData1165() {}

    /** 1.16's {@code new MapData(name)} left every field at its default: centre 0, scale 0, no dimension, no tracking, not locked. */
    public static int noCentre() {
        return 0;
    }

    public static byte noScale() {
        return 0;
    }

    public static ResourceKey<Level> noDimension() {
        return null;
    }

    /** 1.16's {@code MapData.setOrigin(x, z, scale)}: the centre of the map grid cell holding (x, z) at that scale. */
    public static void setOrigin(MapItemSavedData data, double x, double z, int scale) {
        int size = 128 * (1 << scale);
        int cellX = Mth.floor((x + 64.0D) / size);
        int cellZ = Mth.floor((z + 64.0D) / size);
        data.centerX = cellX * size + size / 2 - 64;
        data.centerZ = cellZ * size + size / 2 - 64;
    }

    /**
     * 1.16's {@code MapData.load(tag)} on the map itself (a subclass's {@code super.load(tag)}): 1.21.1 reads the same keys into a new map
     * ({@code MapItemSavedData.load(tag, registries)}); its state is copied into this one.
     */
    public static void load(MapItemSavedData data, CompoundTag tag) {
        MapItemSavedData read = MapItemSavedData.load(tag, registries());
        data.dimension = read.dimension;
        data.centerX = read.centerX;
        data.centerZ = read.centerZ;
        data.scale = read.scale;
        data.trackingPosition = read.trackingPosition;
        data.unlimitedTracking = read.unlimitedTracking;
        data.locked = read.locked;
        data.colors = read.colors;
        data.bannerMarkers.clear();
        data.bannerMarkers.putAll(read.bannerMarkers);
        data.frameMarkers.clear();
        data.frameMarkers.putAll(read.frameMarkers);
        data.decorations.clear();
        data.decorations.putAll(read.decorations);
        data.trackedDecorationCount = read.trackedDecorationCount;
    }

    private static HolderLookup.Provider registries() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}
