package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot;
import org.junit.jupiter.api.Test;

/** A Beta screen may add slots to its container while it draws: those are drawn beside the ones the menu opened with. */
class LateSlotsB173Test {
    private static Slot at(int x, int y) { return new Slot(null, 0, x, y); }

    @Test void slotsAddedAfterOpeningAreLate() {
        var a = at(8, 8);
        var b = at(26, 8);
        assertEquals(List.of(a, b), LegacyB173Menu.lateSlots(List.of(), List.of(a, b)));
        assertEquals(List.of(b), LegacyB173Menu.lateSlots(List.of(a), List.of(a, b)));
        assertEquals(List.of(), LegacyB173Menu.lateSlots(List.of(a, b), List.of(a, b)));
    }

    @Test void aSlotLaidOutAnewAtTheSamePlaceIsStillTheMenus() {
        var moved = at(80, 40);
        assertEquals(List.of(moved), LegacyB173Menu.lateSlots(List.of(at(8, 8), at(26, 8)), List.of(at(8, 8), moved)));
    }
}
