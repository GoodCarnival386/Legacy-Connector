package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.14's and 1.15's {@code LevelData.getDimensionData(type)} and {@code setDimensionData(type, tag)}: a tag per dimension that was saved in level.dat (the
 * End kept its dragon fight there, mod dimensions their own state). 1.16 dropped it; here it is saved data of the overworld, one tag per dimension name.
 */
public final class DimensionData1152 extends SavedData {
    private static final String NAME = "legacyconnector_dimension_data";
    /** A client's level data: nothing is saved there. */
    private static final Map<LevelData, DimensionData1152> CLIENT = Collections.synchronizedMap(new WeakHashMap<>());

    private final CompoundTag tags;

    private DimensionData1152(CompoundTag tags) {
        this.tags = tags;
    }

    @Override
    public CompoundTag save(CompoundTag out, HolderLookup.Provider registries) {
        return out.merge(tags);
    }

    private static DimensionData1152 of(LevelData data) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.overworld() == null || !server.isSameThread()) {
            return CLIENT.computeIfAbsent(data, d -> new DimensionData1152(new CompoundTag()));
        }
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(() -> new DimensionData1152(new CompoundTag()), (tag, registries) -> new DimensionData1152(tag)), NAME);
    }

    /** The dimension's tag, a new empty one when it has none (as then, only {@link #set} keeps it). */
    public static CompoundTag get(LevelData data, LegacyDimensionType1152 type) {
        return of(data).tags.getCompound(type.getRegistryName().toString());
    }

    public static void set(LevelData data, LegacyDimensionType1152 type, CompoundTag tag) {
        DimensionData1152 all = of(data);
        all.tags.put(type.getRegistryName().toString(), tag == null ? new CompoundTag() : tag);
        all.setDirty();
    }
}
