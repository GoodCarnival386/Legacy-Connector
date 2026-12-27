package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.BlockChangeTells;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A changed block of a client level is told to the world listeners of 1.7.10 and 1.12.2 mods ({@link BlockChangeTells}). */
@Mixin(ClientLevel.class)
public abstract class ClientLevelBlockTellsMixin {
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void legacyconnector$tellsOldListeners(BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
        BlockChangeTells.changed((Level) (Object) this, pos, oldState, newState, flags);
    }
}
