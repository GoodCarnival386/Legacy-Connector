package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import org.kylebeep.legacyconnector.core.worldgen.FlatWorldGenerators;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Legacy world generators run in superflat worlds too ({@link FlatWorldGenerators}). */
@Mixin(FlatLevelGeneratorSettings.class)
public abstract class FlatLevelLegacyGeneratorsMixin {
    @WrapOperation(method = "adjustGenerationSettings", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/BiomeGenerationSettings$PlainBuilder;build()Lnet/minecraft/world/level/biome/BiomeGenerationSettings;"))
    private BiomeGenerationSettings legacyconnector$legacyGenerators(BiomeGenerationSettings.PlainBuilder builder, Operation<BiomeGenerationSettings> build,
            Holder<Biome> biome) {
        return FlatWorldGenerators.complete((FlatLevelGeneratorSettings) (Object) this, biome.value().getGenerationSettings().features(), build.call(builder),
                (step, feature) -> builder.addFeature(step, feature), () -> build.call(builder));
    }
}
