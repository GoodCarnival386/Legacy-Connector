package org.kylebeep.legacyconnector.core.original;

import net.minecraft.world.level.block.state.BlockState;

/** How an old version's platform hosts what a world of the original game names. */
public interface OriginalLane {
    /** The modern state of the mod block of that name and metadata; null when this platform has no such block. Called from chunk threads. */
    BlockState block(String name, int meta);
}
