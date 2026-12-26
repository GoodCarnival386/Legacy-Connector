package org.kylebeep.legacyconnector.v1_7_10.bridge;

import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.original.OriginalLane;

/** The 1.7.10 mods' blocks of a world the original game wrote: name and metadata as a mod registered them. */
public final class OriginalBlocks1710 implements OriginalLane {
    @Override
    public BlockState block(String name, int meta) {
        var block = BlockBridge.byName(name);
        return block == null ? null : BlockBridge.toModern(block, meta);
    }
}
