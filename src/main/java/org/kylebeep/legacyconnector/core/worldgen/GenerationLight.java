package org.kylebeep.legacyconnector.core.worldgen;

import java.util.function.IntUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The light a legacy generator reads in a chunk that is being generated. The modern game lights a chunk after its features, so there is none to
 * read yet. Up to 1.12.2 a chunk had its sky light from the moment its terrain stood, column by column: full down to the first block that takes
 * light (glass and fences do not), and from there on every block took its opacity and at least one. The light that comes in from the side was added later, where all the chunks
 * around were loaded. Mushrooms depend on it: they grow below 13, so in the shade of trees and not in the open.
 */
public final class GenerationLight {
    public static final int FULL = 15;

    private GenerationLight() {}

    /** The sky light at the block, 0 in a dimension without a sky and in a chunk that cannot be read. */
    public static int sky(LevelReader level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || RegionChunks.outOfReach(level, pos.getX(), pos.getZ())) return 0;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        if (pos.getY() >= top) return FULL;
        var at = new BlockPos.MutableBlockPos(pos.getX(), 0, pos.getZ());
        return column(pos.getY(), top, y -> opacity(level.getBlockState(at.setY(y)), level, at));
    }

    /** The brighter of sky and block light, without the night's darkening. */
    public static int at(LevelReader level, BlockPos pos) {
        int sky = sky(level, pos);
        return sky == FULL ? FULL : Math.max(sky, level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos));
    }

    /** The light at {@code y} of a column whose highest block is at {@code top - 1} ({@code Chunk.generateSkylightMap}). */
    static int column(int y, int top, IntUnaryOperator opacity) {
        int light = FULL;
        for (int at = top - 1; at >= y && light > 0; at--) {
            int taken = opacity.applyAsInt(at);
            light -= taken == 0 && light != FULL ? 1 : taken;
        }
        return Math.max(0, light);
    }

    /** The old opacity of a block: water and ice took three, the modern ones take one. */
    static int opacity(BlockState state, LevelReader level, BlockPos pos) {
        if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE) || state.getFluidState().is(net.minecraft.world.level.material.Fluids.WATER)
                || state.getFluidState().is(net.minecraft.world.level.material.Fluids.FLOWING_WATER)) return Math.max(3, state.getLightBlock(level, pos));
        return state.getLightBlock(level, pos);
    }
}
