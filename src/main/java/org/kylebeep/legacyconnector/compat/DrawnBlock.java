package org.kylebeep.legacyconnector.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** The block a chunk renderer is drawing. Embeddium's {@code BlockRenderContext} has these methods itself; the mixin on it only adds this interface. */
public interface DrawnBlock {
    BlockPos pos();

    BlockAndTintGetter localSlice();

    BlockState state();
}
