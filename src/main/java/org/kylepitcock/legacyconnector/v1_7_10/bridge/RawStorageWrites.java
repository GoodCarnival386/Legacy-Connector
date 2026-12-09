package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Writes a legacy mod makes straight into chunk storage ({@code ExtendedBlockStorage.func_150818_a} / {@code setExtBlockMetadata}): 1.7.10 changed the
 * section array and nothing else (no neighbour updates, no block added callback, no packet, no relight, no snapshot capture), and mods used it for bulk
 * placement (huge trees, filled areas), relighting and resending the chunk themselves afterwards. The modern equivalent writes the section and does only
 * the bookkeeping the modern game needs to stay consistent, all of it cheap or batched: heightmaps, the section's empty flag for the light engine, one
 * queued light check where the light properties changed, and the block change for clients (collected per chunk and sent once a tick).
 * <p>
 * Returns false (the caller takes the ordinary block change path) off the server thread, for a chunk that is not loaded, and for blocks the shortcut
 * cannot keep consistent: block entities, fluids and points of interest.
 */
public final class RawStorageWrites {
    private RawStorageWrites() {}

    public static boolean write(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel sl) || !sl.getServer().isSameThread() || level.isOutsideBuildHeight(pos)) return false;
        LevelChunk chunk = sl.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return false;
        BlockState old = chunk.getBlockState(pos);
        if (old == state) return true;
        if (old.hasBlockEntity() || state.hasBlockEntity() || !old.getFluidState().isEmpty() || !state.getFluidState().isEmpty()) return false;
        if (net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(old).isPresent()
                || net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(state).isPresent()) return false;
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(pos.getY()));
        boolean wasEmpty = section.hasOnlyAir();
        section.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state, false);
        boolean empty = section.hasOnlyAir();
        if (wasEmpty != empty) sl.getChunkSource().getLightEngine().updateSectionStatus(pos, empty);
        for (var e : chunk.getHeightmaps()) e.getValue().update(pos.getX() & 15, pos.getY(), pos.getZ() & 15, state);
        chunk.setUnsaved(true);
        if (LightEngine.hasDifferentLightProperties(chunk, pos, old, state)) sl.getChunkSource().getLightEngine().checkBlock(pos);
        sl.getChunkSource().blockChanged(pos);
        return true;
    }
}
