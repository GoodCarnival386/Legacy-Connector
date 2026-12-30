package org.kylebeep.legacyconnector.core;

import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The two halves of a double plant (sunflower, lilac, rose bush, peony, tall grass, large fern) are one modern block. Before 1.13 only the
 * lower half held the kind (metadata 0-5) and the upper half (metadata 8) took it from the block below, so an old upper half alone became
 * some default plant: lilac flowers on a rose bush, a peony on tall grass. The upper half takes the lower half's plant; a lower half
 * written under an upper half of another plant turns that upper half into its own.
 */
public final class PlantHalves {
    private PlantHalves() {}

    /**
     * What to place at {@code p} for {@code state}.
     *
     * @param at the block at a position, null where it can't be read
     * @param partner places the other half; it must not run shape updates, which would remove the half that does not match yet
     */
    public static BlockState join(BlockPos p, BlockState state, Function<BlockPos, BlockState> at, BiConsumer<BlockPos, BlockState> partner) {
        if (state == null || !(state.getBlock() instanceof DoublePlantBlock) || !state.hasProperty(DoublePlantBlock.HALF)) return state;
        boolean upper = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
        BlockPos otherPos = upper ? p.below() : p.above();
        BlockState other = at.apply(otherPos);
        if (other == null || !(other.getBlock() instanceof DoublePlantBlock) || !other.hasProperty(DoublePlantBlock.HALF)
                || other.getValue(DoublePlantBlock.HALF) == state.getValue(DoublePlantBlock.HALF) || other.getBlock() == state.getBlock()) {
            return state;
        }
        if (upper) return other.getBlock().defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER); // the plant below decides
        partner.accept(otherPos, state.getBlock().defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        return state;
    }
}
