package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** A respawn without a bed is no news to an older mod; a bed set, moved or lost is (#742). */
class SpawnSetTest {
    @Test
    void onlyARespawnWithoutABedIsKeptBack() {
        BlockPos bed = new BlockPos(1, 64, 1);
        assertTrue(SpawnSet.changesNothing(null, null));
        assertFalse(SpawnSet.changesNothing(bed, null));
        assertFalse(SpawnSet.changesNothing(bed, bed));
        assertFalse(SpawnSet.changesNothing(null, bed));
    }
}
