package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.core.LegacyViewHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** The 1.12.2 view of the stack, kept in the stack (see {@link LegacyViewHolder}). A copy of the stack starts without one. */
@Mixin(ItemStack.class)
public abstract class ItemStackLegacyViewMixin implements LegacyViewHolder {
    @Unique
    private volatile Object legacyconnector$legacyView;
    @Unique
    private volatile Object[] legacyconnector$legacyCaps;

    @Override
    public Object legacyconnector$legacyView() {
        return legacyconnector$legacyView;
    }

    @Override
    public void legacyconnector$legacyView(Object view) {
        legacyconnector$legacyView = view;
    }

    @Override
    public Object[] legacyconnector$legacyCaps() {
        return legacyconnector$legacyCaps;
    }

    @Override
    public void legacyconnector$legacyCaps(Object[] caps) {
        legacyconnector$legacyCaps = caps;
    }
}
