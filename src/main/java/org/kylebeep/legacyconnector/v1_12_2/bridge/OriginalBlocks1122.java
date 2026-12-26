package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.original.OriginalLane;

/** The 1.12.2 mods' blocks of a world the original game wrote: the metadata means what the block's own {@code getStateFromMeta} says. */
public final class OriginalBlocks1122 implements OriginalLane {
    @Override
    public BlockState block(String name, int meta) {
        var block = Registries1122.BLOCKS.getValue(new ResourceLocation(name)); // air for an unknown name
        return block == null ? null : StatesBridge1122.toModern(block.getStateFromMeta(meta));
    }
}
