package legacyconnector.v1_12_2.mcp.mobius.waila.api;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** Draws in the world over the looked-at block, at the end of the world pass. */
public interface IWailaBlockDecorator {
    void decorateBlock(ItemStack itemStack, IWailaDataAccessor accessor, IWailaConfigHandler config);
}
