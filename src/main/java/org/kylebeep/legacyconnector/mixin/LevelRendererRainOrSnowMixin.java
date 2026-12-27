package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.kylebeep.legacyconnector.client.RainOrSnow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A legacy mod's chunk manager decides between rain and snow in its world ({@link RainOrSnow}); two field reads per column without one. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererRainOrSnowMixin {
    @WrapOperation(method = {"renderSnowAndRain", "tickRain"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"), require = 0)
    private Biome.Precipitation legacyconnector$managersTemperature(Biome biome, BlockPos pos, Operation<Biome.Precipitation> original) {
        return RainOrSnow.of(biome, pos, original.call(biome, pos));
    }
}
