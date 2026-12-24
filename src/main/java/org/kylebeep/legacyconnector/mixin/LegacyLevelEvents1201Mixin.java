package org.kylebeep.legacyconnector.mixin;

import javax.annotation.Nullable;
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
 * The level events of mods up to 1.20.1 that 1.21.1's client no longer answers ({@link LevelEvents1201}), and the effects of 1.7.10 and 1.12.2 that are gone
 * or look different, under numbers of the layer's own ({@link OldLevelEvents}); every number of the game itself passes untouched.
 */
@Mixin(LevelRenderer.class)
public abstract class LegacyLevelEvents1201Mixin {
    @Shadow
    @Nullable
    private ClientLevel level;

    @Inject(method = "levelEvent", at = @At("HEAD"))
    private void legacyconnector$formerEvents(int type, BlockPos pos, int data, CallbackInfo ci) {
        if (this.level == null) return;
        LevelEvents1201.play(this.level, type, pos, data);
        OldLevelEvents.show(this.level, type, pos, data);
    }
}
