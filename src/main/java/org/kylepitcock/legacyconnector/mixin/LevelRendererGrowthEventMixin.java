package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LevelEvents1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Level event 2005 (growth particles without a sound), which legacy mods send and 1.21.1's switch no longer has; see {@link LevelEvents1201}. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererGrowthEventMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "levelEvent", at = @At("HEAD"))
    private void legacyconnector$growthParticles(int type, BlockPos pos, int data, CallbackInfo ci) {
        if (type == LevelEvents1201.GROWTH && level != null) LevelEvents1201.addGrowthParticles(level, pos, data);
    }
}
