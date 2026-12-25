package org.kylebeep.legacyconnector.core.worldgen;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Flat modern ground up to y 69: a block of grass, three of dirt, stone. What was set is kept; {@link #put} puts something there before. */
public class FakeGround implements OwnSurface.Ground {
    public static final int TOP = 69;
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private final java.util.Set<BlockPos> high = new java.util.HashSet<>();

    /** A mountain above the old height in one column. */
    public FakeGround raise(int x, int z) {
        high.add(new BlockPos(x, 0, z));
        return this;
    }

    public FakeGround put(int x, int y, int z, Block block) {
        blocks.put(new BlockPos(x, y, z), block.defaultBlockState());
        return this;
    }

    public Block block(int x, int y, int z) {
        return get(x, y, z).getBlock();
    }

    @Override
    public int surface(int x, int z) {
        return high.contains(new BlockPos(x, 0, z)) ? 300 : TOP + 1;
    }

    @Override
    public int floor(int x, int z) {
        return surface(x, z);
    }

    /** The biome ends at x 8 of a chunk. */
    @Override
    public boolean mine(int x, int z) {
        return (x & 15) < 8;
    }

    @Override
    public BlockState get(int x, int y, int z) {
        BlockState there = blocks.get(new BlockPos(x, y, z));
        if (there != null) return there;
        return (y > TOP ? Blocks.AIR : y == TOP ? Blocks.GRASS_BLOCK : y > TOP - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState();
    }

    @Override
    public void set(int x, int y, int z, BlockState state) {
        blocks.put(new BlockPos(x, y, z), state);
    }
}
