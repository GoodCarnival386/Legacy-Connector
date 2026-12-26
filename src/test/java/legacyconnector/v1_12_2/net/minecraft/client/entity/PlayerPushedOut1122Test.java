package legacyconnector.v1_12_2.net.minecraft.client.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** The local player is pushed out of solid blocks towards the nearest side with room for all of it, and not at all where it has room (#336). */
class PlayerPushedOut1122Test {
    private static final BlockPos AT = new BlockPos(0, 65, 0);

    private static Direction out(double x, double z, BlockPos... solid) {
        return EntityPlayerSP.mcc$wayOut(Set.of(solid)::contains, AT, x, z, 2);
    }

    @Test
    void onlyOutOfSolidBlocks() {
        assertNull(out(0.1, 0.5));
        assertNull(out(0.1, 0.5, AT.west(), AT.below())); // a wall beside it and the floor do not push
        assertEquals(Direction.WEST, out(0.1, 0.5, AT));
        assertEquals(Direction.WEST, out(0.1, 0.5, AT.above())); // the head counts
        assertEquals(Direction.NORTH, out(0.1, 0.3, AT, AT.west().above())); // no room for the head in the west
        assertNull(out(0.1, 0.5, AT, AT.west(), AT.east(), AT.north(), AT.south()));
    }
}
