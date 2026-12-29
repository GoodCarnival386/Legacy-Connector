package org.kylebeep.legacyconnector.core.swap;

import java.util.List;

/** Lines of a coremod swap list, for tests of other packages. */
public final class SwapLists {
    private SwapLists() {}

    public static void read(String mc, String... lines) {
        ClassSwaps.read(mc, List.of(lines));
    }
}
