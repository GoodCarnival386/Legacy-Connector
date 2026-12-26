package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;

/**
 * The 1.12.2 side of {@code LegacyTreeGround1710}: a 1.12.2 tree never turned a mod's soil into dirt, Forge told the block {@code onPlantGrow} and
 * the block decided. A modern tree grown on a legacy mod block does the same.
 */
public final class LegacyTreeGround1122 {
    private LegacyTreeGround1122() {}

    /** Whether the ground at the position is a legacy block the tree must leave alone (its {@code onPlantGrow} has been called). */
    public static boolean keeps(LevelReader level, net.minecraft.core.BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof Legacy1122Block)) return false;
        if (level instanceof LevelAccessor access) {
            try {
                var world = WorldBridge1122.wrap(access);
                var soil = BlockPos.mcc$of(pos);
                var state = world.getBlockState(soil);
                state.getBlock().onPlantGrow(state, world, soil, soil.up());
            } catch (RuntimeException | LinkageError e) {
                // the soil's hook failing must not break the tree
                org.kylebeep.legacyconnector.core.degraded.Ledgers.swallowed("1.12.2 Block.onPlantGrow", null, e);
            }
        }
        return true;
    }
}
