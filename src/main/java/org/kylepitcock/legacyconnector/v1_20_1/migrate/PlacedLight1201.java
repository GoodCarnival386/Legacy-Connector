package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockExtension;

/**
 * A mod's block that answers {@code getLightEmission(state, level, pos)} itself (1.15 and 1.16: {@code getLightValue}), so its light may depend on its place,
 * usually on its block entity. Forge always asked with the place. NeoForge first asks without one whether a loaded chunk holds a light at all, unless the
 * block says that its light changes; without that the light was missing after a chunk had loaded. The loader puts this on such classes.
 */
public interface PlacedLight1201 extends IBlockExtension {
    @Override
    default boolean hasDynamicLightEmission(BlockState state) {
        return true;
    }
}
