package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.kylebeep.legacyconnector.core.UnreadHosted;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A chunk saves a block entity's kept data beside its own ({@link UnreadHosted#forChunk}). */
@Mixin({LevelChunk.class, ProtoChunk.class})
public abstract class ChunkUnreadMixin {
    @Inject(method = "getBlockEntityNbtForSaving", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$saveKept(BlockPos pos, HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        cir.setReturnValue(UnreadHosted.forChunk(cir.getReturnValue(), ((ChunkAccess) (Object) this).getBlockEntity(pos)));
    }
}
