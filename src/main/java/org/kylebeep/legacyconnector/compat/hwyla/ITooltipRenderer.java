package org.kylebeep.legacyconnector.compat.hwyla;

import java.awt.Dimension;
import net.minecraft.nbt.CompoundTag;

/** Waila's drawn tooltip part, named by a {@link RenderableTextComponent}. */
public interface ITooltipRenderer {
    Dimension getSize(CompoundTag data, ICommonAccessor accessor);

    void draw(CompoundTag data, ICommonAccessor accessor, int x, int y);
}
