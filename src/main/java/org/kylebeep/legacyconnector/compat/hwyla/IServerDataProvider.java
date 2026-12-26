package org.kylebeep.legacyconnector.compat.hwyla;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Waila's server half: what a tooltip needs from the server. */
public interface IServerDataProvider<T> {
    void appendServerData(CompoundTag data, ServerPlayer player, Level world, T target);
}
