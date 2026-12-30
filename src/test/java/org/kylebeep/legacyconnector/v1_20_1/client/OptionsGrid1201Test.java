package org.kylebeep.legacyconnector.v1_20_1.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A button pulled up beside Done in the old grid stands beside Done, every other one stays where the grid put it. */
class OptionsGrid1201Test {
    private static final List<int[]> LAST_ROW = List.of(new int[] {56, 180, 150, 20}, new int[] {214, 180, 150, 20});
    private static final int[] DONE = {110, 213, 200, 20};

    @Test
    void aButtonPulledUpByItsRowStandsBesideDone() {
        // the row after the last one starts at 204, a padding of -24 puts the button at 180
        assertEquals(213, OptionsGrid1201.y(new int[] {313, 180, 50, 20}, LAST_ROW, DONE, 240));
    }

    @Test
    void aRowOfItsOwnStays() {
        assertEquals(204, OptionsGrid1201.y(new int[] {135, 204, 150, 20}, LAST_ROW, DONE, 240));
    }

    @Test
    void aButtonWithoutAFreePlaceThereStays() {
        assertEquals(180, OptionsGrid1201.y(new int[] {250, 180, 100, 20}, LAST_ROW, DONE, 240)); // Done itself
        assertEquals(195, OptionsGrid1201.y(new int[] {313, 195, 50, 20}, LAST_ROW, DONE, 240)); // below the screen
    }
}
