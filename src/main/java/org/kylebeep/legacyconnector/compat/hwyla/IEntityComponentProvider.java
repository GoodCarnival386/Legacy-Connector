package org.kylebeep.legacyconnector.compat.hwyla;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Waila's tooltip provider for entities; every method is optional. */
public interface IEntityComponentProvider {
    default Entity getOverride(IEntityAccessor accessor, IPluginConfig config) {
        return null;
    }

    default ItemStack getDisplayItem(IEntityAccessor accessor, IPluginConfig config) {
        return ItemStack.EMPTY;
    }

    default void appendHead(List<Component> tooltip, IEntityAccessor accessor, IPluginConfig config) {}

    default void appendBody(List<Component> tooltip, IEntityAccessor accessor, IPluginConfig config) {}

    default void appendTail(List<Component> tooltip, IEntityAccessor accessor, IPluginConfig config) {}
}
