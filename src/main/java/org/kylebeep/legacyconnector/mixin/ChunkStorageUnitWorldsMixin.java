package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import org.kylebeep.legacyconnector.core.UnitWorlds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chunks saved before a second version of a mod came to the world keep the first one's blocks ({@link UnitWorlds}); other worlds pass straight through. */
@Mixin(ChunkStorage.class)
public abstract class ChunkStorageUnitWorldsMixin {
    @ModifyReturnValue(method = "upgradeChunkTag", at = @At("RETURN"))
    private CompoundTag legacyconnector$names(CompoundTag chunk) {
        return UnitWorlds.chunk(chunk);
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void legacyconnector$era(ChunkPos pos, CompoundTag chunk, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        UnitWorlds.stamp(chunk);
    }
}
