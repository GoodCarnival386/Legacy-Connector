package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderGetter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.kylebeep.legacyconnector.core.worldgen.OldBiomeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PACK COMPAT (Distant Horizons): for its fast far land it makes a density without caves of its own, from the generator's settings, and takes it when it agrees
 * with the level's land at most of eight places. The ground of old biomes is in the level's density only, and eight places seldom meet one, so far land showed
 * old biomes on the game's own hills and changed its shape when one came near. Its density gets the same ground.
 */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceHeightFinder_neoforge", remap = false)
public abstract class DistantHorizonsOldGroundMixin {
    @WrapOperation(method = "createCavelessSamplerCandidates", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/RandomState;create(Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;Lnet/minecraft/core/HolderGetter;J)Lnet/minecraft/world/level/levelgen/RandomState;"))
    private static RandomState legacyconnector$oldGround(NoiseGeneratorSettings settings, HolderGetter<?> noises, long seed, Operation<RandomState> original,
            @Local(argsOnly = true) ServerLevel level) {
        return original.call(OldBiomeMap.withGround(level.getChunkSource().getGenerator(), settings), noises, seed);
    }
}
