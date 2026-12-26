package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.function.Function;
import java.util.function.Predicate;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection;

/**
 * A modern caller may ask a block for its energy or fluids without naming a side. A 1.7.10 tile is asked with {@code UNKNOWN} then; one that keeps a setting
 * per side reads its table of six with that direction's number, 6, and failed. It is asked from its real sides instead, as a cable beside it would have.
 */
final class Unsided1710 {
    private Unsided1710() {}

    /** The answer for {@code from}; without a side the first of the six that {@code counts}, else the last one's. */
    static <T> T ask(ForgeDirection from, Function<ForgeDirection, T> tile, Predicate<T> counts) {
        try {
            return tile.apply(from);
        } catch (IndexOutOfBoundsException e) {
            if (from != ForgeDirection.UNKNOWN) throw e;
            T answer = null;
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                answer = tile.apply(side);
                if (counts.test(answer)) break;
            }
            return answer;
        }
    }

    static int amount(ForgeDirection from, Function<ForgeDirection, Integer> tile) {
        return ask(from, tile, n -> n > 0);
    }

    static boolean may(ForgeDirection from, Predicate<ForgeDirection> tile) {
        return ask(from, tile::test, yes -> yes);
    }
}
