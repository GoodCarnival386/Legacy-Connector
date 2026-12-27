package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.core.UnchangedChunkSaves;
import org.kylebeep.legacyconnector.core.UnloadingChunk;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only a hosted mod's tile entity is answered from the chunk it is written with ({@link UnloadingChunk}); a modern one's calls stay the game's. */
@Mixin(LevelChunk.class)
public abstract class LevelChunkWrittenTileMixin {
    @WrapOperation(method = "getBlockEntityNbtForSaving", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;saveWithFullMetadata(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag legacyconnector$written(BlockEntity tile, HolderLookup.Provider registries, Operation<CompoundTag> original) {
        if (!UnloadingChunk.writing()) return original.call(tile, registries);
        boolean hosted = tile instanceof UnchangedChunkSaves.Tile || !LegacyCallers.writtenFor(tile.getClass()).isEmpty();
        return UnloadingChunk.asking(hosted, () -> original.call(tile, registries));
    }
}
