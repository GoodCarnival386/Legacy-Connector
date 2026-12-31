package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Blocks an old mod's tick sets in a chunk that is read from the disk and not in the world yet ({@link ReadyChunks#told}). Mods that bring their ores into
 * old land note such a chunk when its data come, make the ores in a following tick and save "done" with the chunk. The old games had the chunk in the
 * world by then. The blocks go into the chunk itself, so it enters the world and is saved with both the ores and the note, or with neither: a chunk that is
 * let go before is not saved. Nothing waits for a chunk. An entity needs none of this: the game keeps and saves one in a chunk that is not loaded.
 *
 * <p>Other threads know the chunk by then. Land made beside it reads its blocks, as it reads those of a chunk in the world while the server thread writes to
 * them. Its light steps fill the table of what the sky reaches from its blocks, so that table and the light are left alone until the chunk enters the world,
 * when they are done ({@link #entered}). C2ME saves on another thread, a chunk that is marked: the mark waits until the mod's callback is over ({@link #over}),
 * so what is saved has all of its blocks, and the write does not claim the section, which the game answers with a crash when the saving thread has it.
 */
public final class LateWrites {
    private LateWrites() {}

    private static final List<Heightmap.Types> KEPT_HEIGHTS = List.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE);

    /** What to do when the chunk enters the world: the places whose light changed, and those that made a section of nothing one of blocks or the
     * reverse. */
    private record Owed(List<BlockPos> light, List<BlockPos> sections) {}

    /** Both the server thread's own. */
    private static final Map<LevelChunk, Owed> OWED = new WeakHashMap<>();
    private static final List<LevelChunk> WRITTEN = new ArrayList<>();

    private static Owed owed(LevelChunk chunk) {
        return OWED.computeIfAbsent(chunk, c -> new Owed(new ArrayList<>(), new ArrayList<>()));
    }

    /** The mod's tick callback has ended, whichever way: the chunks it wrote to are to be saved. */
    static void over() {
        if (WRITTEN.isEmpty()) return;
        for (LevelChunk chunk : WRITTEN) {
            Owed owed = OWED.get(chunk);
            // saved without having been in the world, it is lit anew when it is read again. (This marks the chunk as well, so not before.)
            if (owed != null && !owed.light.isEmpty()) chunk.setLightCorrect(false);
            chunk.setUnsaved(true);
        }
        WRITTEN.clear();
    }

    /** The chunk is in the world: its light follows the blocks it was given before, as after any change of a block. On the server thread. */
    public static void entered(ServerLevel level, LevelChunk chunk) {
        if (OWED.isEmpty()) return;
        Owed owed = OWED.remove(chunk);
        if (owed == null) return;
        var engine = level.getChunkSource().getLightEngine();
        for (BlockPos pos : owed.sections) engine.updateSectionStatus(pos, chunk.getSection(chunk.getSectionIndex(pos.getY())).hasOnlyAir());
        if (!owed.light.isEmpty()) {
            chunk.initializeLightSources();
            chunk.setLightCorrect(true);
            for (BlockPos pos : owed.light) engine.checkBlock(pos);
        }
    }

    /** The block entity of a block that was set in such a chunk, else null; those the disk has for the chunk are not made yet. */
    public static BlockEntity tile(LevelAccessor level, BlockPos pos) {
        if (!LegacyTickTurns.running() || !(level instanceof ServerLevel server)) return null;
        LevelChunk chunk = told(server, pos.getX() >> 4, pos.getZ() >> 4);
        return chunk == null ? null : chunk.getBlockEntities().get(pos);
    }

    private static LevelChunk told(ServerLevel level, int cx, int cz) {
        return ReadyChunks.now(level, cx, cz) != null ? null : ReadyChunks.told(level, cx, cz);
    }

    /** The server is stopping. */
    public static void drop() {
        OWED.clear();
        WRITTEN.clear();
    }

    /** The chunk such a write goes into, or null: the write takes its usual way. That is so where a block of the disk has a block entity. */
    public static LevelChunk chunk(ServerLevel level, BlockPos pos, BlockState state) {
        if (!LegacyTickTurns.running()) return null;
        LevelChunk chunk = told(level, pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || chunk.isOutsideBuildHeight(pos)) return null;
        // its data wait to be read over whatever stands there when the chunk enters the world
        return chunk.getBlockState(pos).hasBlockEntity() && !chunk.getBlockEntities().containsKey(pos) ? null : chunk;
    }

    /** As the game's chunk does with a change of a block. It hands the block entity to the world, which ticks it, when it enters it. */
    private static void tile(LevelChunk chunk, BlockPos pos, BlockState before, BlockState state) {
        BlockEntity there = chunk.getBlockEntities().get(pos);
        if (there != null && (!before.is(state.getBlock()) || !state.hasBlockEntity())) {
            chunk.getBlockEntities().remove(pos);
            there.setRemoved();
            there = null;
        }
        if (there != null) there.setBlockState(state);
        else if (state.hasBlockEntity() && state.getBlock() instanceof EntityBlock maker) {
            BlockEntity made = maker.newBlockEntity(pos, state);
            if (made != null) chunk.addAndRegisterBlockEntity(made);
        }
    }

    /** Sets the block in a chunk of {@link #chunk}; false when it is there already. No callback of the block runs: they look at the world around it. */
    public static boolean put(ServerLevel level, LevelChunk chunk, BlockPos pos, BlockState state) {
        int x = pos.getX() & 15, y = pos.getY(), z = pos.getZ() & 15;
        int index = chunk.getSectionIndex(y);
        var section = chunk.getSection(index);
        boolean wasEmpty = section.hasOnlyAir();
        BlockState before = section.setBlockState(x, y & 15, z, state, false);
        if (before == state) return false;
        tile(chunk, pos.immutable(), before, state);
        for (Heightmap.Types type : KEPT_HEIGHTS) chunk.getOrCreateHeightmapUnprimed(type).update(x, y, z, state);
        boolean empty = section.hasOnlyAir();
        if (wasEmpty != empty) owed(chunk).sections.add(pos.immutable());
        if (LightEngine.hasDifferentLightProperties(chunk, pos, before, state)) owed(chunk).light.add(pos.immutable());
        // liquids flow, and shapes join, once the chunks around it are there, as for generated blocks
        if (!state.getFluidState().isEmpty() || !state.isAir() && !state.canOcclude()) chunk.addPackedPostProcess(
                net.minecraft.world.level.chunk.ProtoChunk.packOffsetCoordinates(pos), index);
        if (!WRITTEN.contains(chunk)) WRITTEN.add(chunk);
        return true;
    }
}
