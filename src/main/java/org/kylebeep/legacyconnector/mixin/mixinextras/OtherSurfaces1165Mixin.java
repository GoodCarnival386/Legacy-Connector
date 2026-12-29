package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.kylebeep.legacyconnector.v1_16_5.world.OverworldSurface1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.16 biomes' own surface builders in the nether and the end ({@link OverworldSurface1165#joinOther}). At the two calls and not in
 * {@code surfaceRule} itself: TerraBlender answers that method before anything else in it runs.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class OtherSurfaces1165Mixin {
    @Shadow @Final private Holder<NoiseGeneratorSettings> settings;

    @ModifyExpressionValue(method = {
            "buildSurface(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/blending/Blender;)V",
            "applyCarvers"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;surfaceRule()Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;"))
    private SurfaceRules.RuleSource legacyconnector$legacySurfaces(SurfaceRules.RuleSource own) {
        return OverworldSurface1165.joinOther(settings.value(), own);
    }
}
