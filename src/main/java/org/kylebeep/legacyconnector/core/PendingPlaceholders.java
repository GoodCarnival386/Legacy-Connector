package org.kylebeep.legacyconnector.core;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * The note a chunk keeps for a block with a block entity that generation wrote and that no block entity was made for yet ({@code id: DUMMY}). A loaded
 * chunk that takes that block away again before the note was used ({@code LevelChunk.removeBlockEntity} drops made block entities only) logged two
 * warnings a block when it got its ticks ("Tried to load a DUMMY block entity ... found block air"). The note goes with the block; one that holds data
 * stays as the game left it.
 */
public final class PendingPlaceholders {
    private PendingPlaceholders() {}

    public static void removed(Map<BlockPos, CompoundTag> pending, BlockPos pos) {
        if (pending.isEmpty()) return;
        CompoundTag note = pending.get(pos);
        if (note != null && "DUMMY".equals(note.getString("id"))) pending.remove(pos);
    }
}
