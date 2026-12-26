package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import org.kylebeep.legacyconnector.core.worldgen.OldGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The sampler for single biome lookups gets the quick depth of the old biomes' ground ({@link OldGround#forLookups}); a chunk makes its own sampler. */
@Mixin(RandomState.class)
public abstract class RandomStateLookupDepthMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/NoiseRouter;depth()Lnet/minecraft/world/level/levelgen/DensityFunction;"))
    private DensityFunction legacyconnector$quickDepth(DensityFunction depth) {
        return OldGround.forLookups(depth);
    }
}
