package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.kylebeep.legacyconnector.core.original.OriginalChunks;
import org.kylebeep.legacyconnector.core.original.OriginalIds;
import org.spongepowered.asm.mixin.Mixin;

/** Chunks of a world the original game wrote keep their mods' blocks ({@link OriginalChunks}); every other world passes straight through. */
@Mixin(ChunkStorage.class)
public abstract class ChunkStorageOriginalWorldMixin {
    @WrapMethod(method = "upgradeChunkTag")
    private CompoundTag legacyconnector$originalChunk(ResourceKey<Level> dimension, Supplier<DimensionDataStorage> storage, CompoundTag chunk,
            Optional<?> generator, Operation<CompoundTag> game) {
        if (OriginalIds.current() == null) return game.call(dimension, storage, chunk, generator);
        return OriginalChunks.upgrade(chunk, tag -> game.call(dimension, storage, tag, generator), OriginalChunks.keptDir(dimension));
    }
}
