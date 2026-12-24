package org.kylebeep.legacyconnector.v1_20_1.migrate;

import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * {@code AbstractSelectionList} up to 1.20.1: the scroll bar stood 124 right of half the list's width, whatever the row width and the list's left edge, and a row took
 * the mouse only left of it. 1.21.1 puts the bar beside the rows. A mod's list with wider rows says {@code super.getScrollbarPosition() + 15} or draws next to that place.
 * Read from the class of 1.14.4 to 1.20.1.
 */
public final class OldList1201 {
    private OldList1201() {}

    /** Whether the list's class is a legacy mod's. */
    public static boolean old(Class<?> list) {
        return DamageRules1201.inPlace(LegacyCallers.writtenFor(list));
    }

    public static int scrollbar(int width) {
        return width / 2 + 124;
    }
}
