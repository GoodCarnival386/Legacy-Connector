package org.kylebeep.legacyconnector.compat.hwyla;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Waila's tooltip provider for blocks; every method is optional. */
public interface IComponentProvider {
    default ItemStack getStack(IDataAccessor accessor, IPluginConfig config) {
        return ItemStack.EMPTY;
    }

    default void appendHead(List<Component> tooltip, IDataAccessor accessor, IPluginConfig config) {}

    default void appendBody(List<Component> tooltip, IDataAccessor accessor, IPluginConfig config) {}

    default void appendTail(List<Component> tooltip, IDataAccessor accessor, IPluginConfig config) {}
}
