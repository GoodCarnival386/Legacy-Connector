package org.kylebeep.legacyconnector.core.worldgen;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.WorldGenTickAccess;

/**
 * The generation region {@link NetherAdditions} work in: only its centre takes blocks. One set beside it stays in the region's own memory, so a feature finds what it
 * has built itself, and goes with the next feature; the chunk there gets it when its own additions are made. Ore veins ask {@link #ensureCanWrite} and leave it out.
 */
final class AdditionRegion extends WorldGenRegion {
    private final Holder<Biome> nether;
    private final Map<BlockPos, BlockState> beside = new HashMap<>();
    private final LevelTickAccess<Block> blockTicks;
    private final LevelTickAccess<Fluid> fluidTicks;

    AdditionRegion(WorldGenRegion held, ChunkAccess centre, Holder<Biome> nether) {
        super(held.getLevel(), held.cache, PopulationOrder.stepAround(held, centre), centre);
        this.nether = nether;
        blockTicks = new WorldGenTickAccess<>(pos -> inside(pos) ? centre.getBlockTicks() : BlackholeTickAccess.emptyContainer());
        fluidTicks = new WorldGenTickAccess<>(pos -> inside(pos) ? centre.getFluidTicks() : BlackholeTickAccess.emptyContainer());
    }

    /** The next feature or structure starts; {@code what} names it should it crash. */
    void next(Supplier<String> what) {
        beside.clear();
        setCurrentlyGenerating(what);
    }

    private boolean inside(BlockPos pos) {
        return pos.getX() >> 4 == getCenter().x && pos.getZ() >> 4 == getCenter().z;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (!beside.isEmpty()) {
            BlockState own = beside.get(pos);
            if (own != null) return own;
        }
        return super.getBlockState(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return inside(pos) || !beside.containsKey(pos) ? super.getBlockEntity(pos) : null;
    }

    @Override
    public boolean ensureCanWrite(BlockPos pos) {
        return inside(pos) && super.ensureCanWrite(pos);
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState state, int flags, int limit) {
        if (inside(pos)) return super.setBlock(pos, state, flags, limit);
        if (getCenter().getChessboardDistance(pos.getX() >> 4, pos.getZ() >> 4) > 1 || isOutsideBuildHeight(pos)) return false;
        beside.put(pos.immutable(), state);
        return true;
    }

    @Override
    public boolean addFreshEntity(Entity entity) {
        return inside(entity.blockPosition()) && super.addFreshEntity(entity);
    }

    @Override
    public LevelTickAccess<Block> getBlockTicks() {
        return blockTicks;
    }

    @Override
    public LevelTickAccess<Fluid> getFluidTicks() {
        return fluidTicks;
    }

    /**
     * The chunk beside the centre as it is. The centre need not be the chunk whose features step runs, so a neighbour of it can be at any stage, and the
     * region throws for one that is not as far as the step would have it ({@link LateRegion} has the same).
     */
    private ChunkAccess beside(int x, int z, ChunkStatus least) {
        if (getCenter().getChessboardDistance(x, z) > 1 || !cache.contains(x, z)) return null;
        GenerationChunkHolder holder = cache.get(x, z);
        return holder == null ? null : holder.getChunkIfPresentUnchecked(least);
    }

    @Override
    public ChunkAccess getChunk(int x, int z, ChunkStatus status, boolean load) {
        ChunkAccess chunk = beside(x, z, ChunkStatus.EMPTY);
        return chunk != null ? chunk : super.getChunk(x, z, status, load);
    }

    /** A chunk that has no biomes yet, beside the centre or further off, where the region would throw, is the game's Nether like the rest of the additions. */
    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        ChunkAccess chunk = beside(QuartPos.toSection(quartX), QuartPos.toSection(quartZ), ChunkStatus.BIOMES);
        return chunk != null ? chunk.getNoiseBiome(quartX, quartY, quartZ) : nether;
    }
}
