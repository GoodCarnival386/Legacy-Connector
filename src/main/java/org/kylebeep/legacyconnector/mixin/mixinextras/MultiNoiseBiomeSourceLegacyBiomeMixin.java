package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.kylebeep.legacyconnector.core.worldgen.BiomeVariants;
import org.kylebeep.legacyconnector.core.worldgen.OwnBiomePlacement;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Legacy biomes in the overworld: without TerraBlender they replace the biome the source (or a mod's change to it) chose ({@link OwnBiomePlacement}), and
 * with or without it a place may get a variant of its biome ({@link BiomeVariants}).
 */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceLegacyBiomeMixin {
    @WrapMethod(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;")
    private Holder<Biome> legacyconnector$placeLegacyBiomes(int x, int y, int z, Climate.Sampler sampler, Operation<Holder<Biome>> original) {
        MultiNoiseBiomeSource source = (MultiNoiseBiomeSource) (Object) this;
        return BiomeVariants.apply(source, OwnBiomePlacement.replace(source, original.call(x, y, z, sampler), x, y, z, sampler), x, y, z, sampler);
    }
}
