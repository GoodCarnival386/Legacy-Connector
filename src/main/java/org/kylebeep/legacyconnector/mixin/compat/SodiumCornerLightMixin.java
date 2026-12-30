package org.kylebeep.legacyconnector.mixin.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.compat.sodium.SodiumCornerLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PACK COMPAT (Sodium 0.8, mod id "sodium"): see {@link SodiumCornerLight}. Does nothing without Sodium. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext", remap = false)
public abstract class SodiumCornerLightMixin {
    @Shadow(remap = false)
    protected BlockAndTintGetter level;
    @Shadow(remap = false)
    protected BlockState state;
    @Shadow(remap = false)
    protected BlockPos pos;

    @Inject(method = "prepareAoInfo(Z)V", at = @At("HEAD"), remap = false, require = 0)
    private void legacyconnector$nextBlock(boolean modelAo, CallbackInfo ci) {
        SodiumCornerLight.nextBlock(state);
    }

    @Inject(method = "shadeQuad", at = @At(value = "INVOKE", shift = At.Shift.AFTER, remap = false,
            target = "Lnet/caffeinemc/mods/sodium/client/model/light/LightPipeline;calculate(Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;Lnet/minecraft/core/BlockPos;Lnet/caffeinemc/mods/sodium/client/model/light/data/QuadLightData;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;ZZ)V"),
            remap = false, require = 0)
    private void legacyconnector$cornerLight(@Coerce Object quad, @Coerce Object lightMode, boolean emissive, @Coerce Object shadeMode, CallbackInfo ci) {
        SodiumCornerLight.light(this, quad, lightMode, level, state, pos);
    }
}
