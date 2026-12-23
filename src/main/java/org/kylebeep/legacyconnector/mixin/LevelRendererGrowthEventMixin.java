package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.kylebeep.legacyconnector.core.OldLevelEvents;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LevelEvents1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Level event 2005 (growth particles without a sound), which 1.20.1 mods send and 1.21.1's switch no longer has; see {@link LevelEvents1201}. The effects
 * of 1.7.10 and 1.12.2 that are gone or look different come under numbers of the layer's own ({@link OldLevelEvents}).
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererGrowthEventMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "levelEvent", at = @At("HEAD"))
    private void legacyconnector$growthParticles(int type, BlockPos pos, int data, CallbackInfo ci) {
        if (level == null) return;
        if (type == LevelEvents1201.GROWTH) LevelEvents1201.addGrowthParticles(level, pos, data);
        else OldLevelEvents.show(level, type, pos, data);
    }
}
