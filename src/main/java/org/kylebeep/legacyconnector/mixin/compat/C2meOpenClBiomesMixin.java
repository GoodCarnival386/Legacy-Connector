package org.kylebeep.legacyconnector.mixin.compat;

import net.minecraft.world.level.biome.BiomeSource;
import org.kylebeep.legacyconnector.core.worldgen.BiomeVariants;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;
import org.kylebeep.legacyconnector.core.worldgen.OwnBiomePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * PACK COMPAT (C2ME OpenCL Acceleration Module): it copies a multi-noise source's climate table to the graphics card and fills the biomes of new chunks from
 * the copy, without asking the source. The legacy biomes are placed when the source is asked ({@link OwnBiomePlacement}), so {@code /locate} and seed viewers
 * showed them and the land did not have them. The module turns its biome step off for TerraBlender, Biolith and Biomes O' Plenty for the same reason; here it is
 * given no source for the worlds with legacy biomes, which makes it fill their biomes the game's own way. Terrain stays on the graphics card, and so do the
 * biomes of every other world.
 */
@Pseudo
@Mixin(targets = "com.ishland.c2me.opts.accel.opencl.common.compiler.OpenCLCGen$ContextImpl", remap = false)
public abstract class C2meOpenClBiomesMixin {
    @ModifyVariable(method = "genBiomeTree", at = @At("HEAD"), argsOnly = true, require = 0)
    private BiomeSource legacyconnector$askTheSourceForLegacyBiomes(BiomeSource source) {
        return OwnBiomePlacement.placesIn(source) || OldBiomeMap.placesIn(source) || BiomeVariants.placesIn(source) ? null : source;
    }
}
