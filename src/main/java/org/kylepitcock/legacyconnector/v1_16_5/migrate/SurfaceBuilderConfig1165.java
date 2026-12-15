package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.level.block.state.BlockState;

/** 1.16's {@code SurfaceBuilderBaseConfiguration} (MCP {@code SurfaceBuilderConfig}): top, under and underwater blocks. See {@link ConfiguredSurfaceBuilder1165}. */
public class SurfaceBuilderConfig1165 implements SurfaceBuilderConfiguration1165 {
    private final BlockState topMaterial;
    private final BlockState underMaterial;
    private final BlockState underwaterMaterial;

    public SurfaceBuilderConfig1165(BlockState topMaterial, BlockState underMaterial, BlockState underwaterMaterial) {
        this.topMaterial = topMaterial;
        this.underMaterial = underMaterial;
        this.underwaterMaterial = underwaterMaterial;
    }

    @Override
    public BlockState getTopMaterial() {
        return topMaterial;
    }

    @Override
    public BlockState getUnderMaterial() {
        return underMaterial;
    }

    public BlockState getUnderwaterMaterial() {
        return underwaterMaterial;
    }
}
