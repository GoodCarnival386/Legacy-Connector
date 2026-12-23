package org.kylepitcock.legacyconnector.mixin;

import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LevelEvents1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The level events of mods up to 1.20.1 that 1.21.1's client no longer answers ({@link LevelEvents1201}); every number of the game itself passes untouched. */
@Mixin(LevelRenderer.class)
public abstract class LegacyLevelEvents1201Mixin {
    @Shadow
    @Nullable
    private ClientLevel level;

    @Inject(method = "levelEvent", at = @At("HEAD"))
    private void legacyconnector$formerEvents(int type, BlockPos pos, int data, CallbackInfo ci) {
        if (this.level != null) LevelEvents1201.play(this.level, type, pos, data);
    }
}
