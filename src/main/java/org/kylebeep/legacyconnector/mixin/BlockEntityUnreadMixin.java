package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.api.internal.InPlaceMods;
import org.kylebeep.legacyconnector.core.UnreadHosted;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The saved data of a translated mod's block entity that throws while loading is kept instead of dropped with the next save ({@link UnreadHosted}). */
@Mixin(BlockEntity.class)
public abstract class BlockEntityUnreadMixin implements UnreadHosted.Holder {
    @Unique private CompoundTag legacyconnector$unread;

    @Override
    public void legacyconnector$keepUnread(CompoundTag saved) {
        legacyconnector$unread = saved;
    }

    @Inject(method = "loadStatic", at = @At("RETURN"), cancellable = true)
    private static void legacyconnector$keepWhatFailed(BlockPos pos, BlockState state, CompoundTag tag, HolderLookup.Provider registries,
            CallbackInfoReturnable<BlockEntity> cir) {
        if (cir.getReturnValue() != null) return;
        BlockEntity kept = UnreadHosted.blockEntity(pos, state, tag, InPlaceMods::isInPlaceNamespace);
        if (kept != null) cir.setReturnValue(kept);
    }

    @Inject(method = "saveWithFullMetadata", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$saveWhatWasRead(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        if (legacyconnector$unread != null) cir.setReturnValue(legacyconnector$unread.copy());
    }
}
