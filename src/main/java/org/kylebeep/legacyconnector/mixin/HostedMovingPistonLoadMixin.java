package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.HostedMovingPiston;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A moving block saved with an old mod's tile entity in it comes back with that one ({@link HostedMovingPiston}). */
@Mixin(BlockEntity.class)
public abstract class HostedMovingPistonLoadMixin {
    @Inject(method = "loadStatic", at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$moving(BlockPos pos, BlockState state, CompoundTag tag, HolderLookup.Provider registries,
            CallbackInfoReturnable<BlockEntity> cir) {
        BlockEntity own = HostedMovingPiston.load(pos, state, tag, registries);
        if (own != null) cir.setReturnValue(own);
    }
}
