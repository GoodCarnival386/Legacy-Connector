package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.core.ChunkPacketTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Block entities of 1.13.2 to 1.17.1 mods read the data of a chunk packet once the chunk is in the level ({@link ChunkPacketTags}). */
@Mixin(LevelChunk.class)
public abstract class LevelChunkPacketTagsMixin {
    @WrapOperation(method = "lambda$replaceWithPacketData$3", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;handleUpdateTag(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V"), require = 0)
    private void legacyconnector$afterTheChunk(BlockEntity blockEntity, CompoundTag tag, HolderLookup.Provider registries, Operation<Void> original) {
        ChunkPacketTags.read(blockEntity, () -> original.call(blockEntity, tag, registries));
    }
}
