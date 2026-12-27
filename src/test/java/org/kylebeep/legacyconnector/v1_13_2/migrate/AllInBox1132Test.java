package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class AllInBox1132Test {
    /** As a grave's search does it: the columns of a chunk in a list, the nearest first. */
    @Test
    void aListOfABoxHoldsEveryPosition() {
        List<BlockPos> all = new ArrayList<>();
        Members1132.allInBox(new BlockPos(15, 0, 15), new BlockPos(0, 0, 0)).forEach(all::add);
        assertEquals(256, new HashSet<>(all).size());
        assertEquals(new BlockPos(1, 0, 0), all.get(1));
        all.sort(Comparator.comparingDouble(p -> p.distSqr(new BlockPos(3, 0, 4))));
        assertEquals(new BlockPos(3, 0, 4), all.get(0));
        assertFalse(all.get(0) instanceof BlockPos.MutableBlockPos);
    }

    /** The corners count as they are at the call, and the box can be walked twice. */
    @Test
    void theCornersAreReadAtTheCall() {
        BlockPos.MutableBlockPos corner = new BlockPos.MutableBlockPos(1, 1, 1);
        Iterable<BlockPos> box = Members1132.allInBox(BlockPos.ZERO, corner);
        corner.set(9, 9, 9);
        for (int walk = 0; walk < 2; walk++) {
            List<BlockPos> all = new ArrayList<>();
            box.forEach(all::add);
            assertEquals(8, new HashSet<>(all).size());
        }
        List<BlockPos> ints = new ArrayList<>();
        Members1132.allInBox(0, 0, 0, 1, 1, 1).forEach(ints::add);
        assertEquals(8, new HashSet<>(ints).size());
    }
}
