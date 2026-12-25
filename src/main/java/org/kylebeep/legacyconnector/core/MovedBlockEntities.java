package org.kylebeep.legacyconnector.core;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A block entity of the game, or of a modern mod, that a legacy mod carries to another place. The old game's tile entity was an object of its own:
 * a mover (frames, pistons, a carrying wand) took it out of the world, set the block elsewhere and put the same object there. The modern block has made
 * a new, empty block entity by then and none can change its place, so the new one takes over what the old one holds.
 */
public final class MovedBlockEntities {
    private MovedBlockEntities() {}

    /** Everything {@code from} would save goes into {@code to}; false when they are of different types. */
    public static boolean copy(BlockEntity from, BlockEntity to, HolderLookup.Provider registries) {
        if (from.getType() != to.getType()) return false;
        if (from != to) {
            to.loadWithComponents(from.saveWithoutMetadata(registries), registries);
            changed(to);
        }
        return true;
    }

    /** The block entity is saved with its chunk and shown anew to the players around. */
    public static void changed(BlockEntity be) {
        be.setChanged();
        if (be.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            level.sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }
}
