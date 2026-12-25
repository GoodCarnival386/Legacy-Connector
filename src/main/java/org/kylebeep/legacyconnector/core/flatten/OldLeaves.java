package org.kylebeep.legacyconnector.core.flatten;

import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Vanilla leaves as old code writes them. 1.7.10 and 1.12.2 keep two marks in a leaf's metadata: 4, it never decays (a leaf placed by hand, a mod's
 * decoration), and 8, look for wood at the next random tick. A leaf with neither stays until wood or a leaf near it breaks. The modern leaf counts its distance
 * to wood instead: 7, the default state, goes at the next random tick.
 */
public final class OldLeaves {
    private OldLeaves() {
    }

    private static boolean counted(BlockState state) {
        return state.getBlock() instanceof LeavesBlock && state.hasProperty(LeavesBlock.DISTANCE) && state.hasProperty(LeavesBlock.PERSISTENT);
    }

    /** The state a written leaf starts with: beside wood, until a change next to it has the distance counted again. */
    public static BlockState written(BlockState state) {
        return counted(state) && state.getValue(LeavesBlock.DISTANCE) == 7 && !state.getValue(LeavesBlock.PERSISTENT) ? state.setValue(LeavesBlock.DISTANCE, 1) : state;
    }

    /** The leaf that never decays, metadata 4. */
    public static BlockState lasting(BlockState state) {
        return counted(state) ? state.setValue(LeavesBlock.PERSISTENT, true) : state;
    }

    static boolean isOldName(String name) {
        return name.equals("minecraft:leaves") || name.equals("minecraft:leaves2");
    }

    /**
     * The wood of a leaf's metadata: both versions read an item's damage {@code & 3} too, so a stack made with the metadata of a leaf that never decays is
     * still birch. Damages that are no metadata (the wildcard) stay as they are.
     */
    static int kind(int damage) {
        return damage >= 0 && damage < 16 ? damage & 3 : damage;
    }

    /** Whether the leaf can decay at all. */
    public static boolean decays(BlockState state) {
        return counted(state) && !state.getValue(LeavesBlock.PERSISTENT);
    }

    /** The state of the metadata table for a leaf of the world: old metadata knows no distance and no water. */
    static BlockState plain(BlockState state) {
        if (!counted(state)) return state;
        state = state.setValue(LeavesBlock.DISTANCE, 7);
        return state.hasProperty(LeavesBlock.WATERLOGGED) ? state.setValue(LeavesBlock.WATERLOGGED, false) : state;
    }
}
