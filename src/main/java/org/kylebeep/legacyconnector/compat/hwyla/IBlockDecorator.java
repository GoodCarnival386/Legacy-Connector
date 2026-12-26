package org.kylebeep.legacyconnector.compat.hwyla;

import net.minecraft.world.item.ItemStack;

/** Waila's in-world decoration of the block looked at. */
public interface IBlockDecorator {
    void decorateBlock(ItemStack stack, IDataAccessor accessor, IPluginConfig config);
}
