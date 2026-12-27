package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;
import org.kylebeep.legacyconnector.core.UnitWorlds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same for the entities, which have files of their own ({@link ChunkStorageUnitWorldsMixin}). The points of interest beside them name no mod's content. */
@Mixin(SimpleRegionStorage.class)
public abstract class SimpleRegionStorageUnitWorldsMixin {
    @ModifyReturnValue(method = "upgradeChunkTag(Lnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"))
    private CompoundTag legacyconnector$names(CompoundTag chunk) {
        return chunk != null && chunk.contains("Entities") ? UnitWorlds.chunk(chunk) : chunk;
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void legacyconnector$era(ChunkPos pos, CompoundTag chunk, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (chunk != null && chunk.contains("Entities")) UnitWorlds.stamp(chunk);
    }
}
