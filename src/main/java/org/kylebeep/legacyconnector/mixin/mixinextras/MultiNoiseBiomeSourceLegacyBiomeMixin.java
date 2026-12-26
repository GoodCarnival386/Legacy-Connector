package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;
import org.kylebeep.legacyconnector.core.worldgen.OwnBiomePlacement;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Legacy biomes in the overworld replace the biome the source (or a mod's change to it, TerraBlender's regions included) chose: the old biome map's
 * ({@link OldBiomeMap}), and without TerraBlender the other versions' ({@link OwnBiomePlacement}).
 */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceLegacyBiomeMixin {
    @WrapMethod(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;")
    private Holder<Biome> legacyconnector$placeLegacyBiomes(int x, int y, int z, Climate.Sampler sampler, Operation<Holder<Biome>> original) {
        MultiNoiseBiomeSource source = (MultiNoiseBiomeSource) (Object) this;
        return OldBiomeMap.replace(source, OwnBiomePlacement.replace(source, original.call(x, y, z, sampler), x, y, z, sampler), x, y, z, sampler);
    }
}
