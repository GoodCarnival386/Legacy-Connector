package org.kylebeep.legacyconnector.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/** The block a chunk renderer is drawing. Embeddium's {@code BlockRenderContext} has both methods itself; the mixin on it only adds this interface. */
public interface DrawnBlock {
    BlockPos pos();

    BlockAndTintGetter localSlice();
}
