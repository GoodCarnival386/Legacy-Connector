package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * A chunk's block without a position object: map, radar and height scans of old mods ask for thousands a frame, most of them air. The answer is
 * that of {@code getBlockState}.
 */
public final class ChunkBlocks {
    private ChunkBlocks() {}

    /** World coordinates. */
    public static BlockState at(ChunkAccess chunk, int x, int y, int z) {
        // only the plain loaded chunk: an empty one, a chunk in the making and the debug world answer in their own way
        if (chunk.getClass() == LevelChunk.class && !((LevelChunk) chunk).getLevel().isDebug()) {
            int index = chunk.getSectionIndex(y);
            LevelChunkSection[] sections = chunk.getSections();
            return index < 0 || index >= sections.length ? Blocks.AIR.defaultBlockState() : in(sections[index], x, y, z);
        }
        return chunk.getBlockState(new BlockPos(x, y, z));
    }

    static BlockState in(LevelChunkSection section, int x, int y, int z) {
        return section.hasOnlyAir() ? Blocks.AIR.defaultBlockState() : section.getBlockState(x & 15, y & 15, z & 15);
    }
}
