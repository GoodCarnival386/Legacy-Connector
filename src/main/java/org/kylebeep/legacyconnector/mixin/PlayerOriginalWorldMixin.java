package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.kylebeep.legacyconnector.core.original.OriginalPlayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The stacks of an original world's player become the hosted ones before the game reads them ({@link OriginalPlayers#load}). */
@Mixin(ServerPlayer.class)
public abstract class PlayerOriginalWorldMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void legacyconnector$originalStacks(CompoundTag tag, CallbackInfo ci) {
        OriginalPlayers.load(tag, ((ServerPlayer) (Object) this).registryAccess());
    }
}
