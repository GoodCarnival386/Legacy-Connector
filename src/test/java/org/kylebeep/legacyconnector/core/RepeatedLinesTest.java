package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.RepeatedLines.Answer;

/** A console shows twenty lines of one kind a minute. */
class RepeatedLinesTest {
    private static int shown(RepeatedLines lines, String format, long from, int times) {
        int shown = 0;
        for (int i = 0; i < times; i++) if (lines.ask("LegacyConnector/Reflection", format, from + i) != Answer.HIDE) shown++;
        return shown;
    }

    @Test
    void oneKindIsLimitedAndOthersAreNot() {
        RepeatedLines lines = new RepeatedLines(RepeatedLines.nobodyTold());
        assertEquals(20, shown(lines, "{} threw {}", 1_000, 500));
        assertEquals(5, shown(lines, "{} is missing", 1_000, 5));
        assertEquals(20, shown(lines, "{} threw {}", 61_000, 500), "the next minute starts again");
    }

    @Test
    void thePlayerIsToldOnceForAKind() {
        RepeatedLines lines = new RepeatedLines(RepeatedLines.nobodyTold());
        int told = 0;
        for (int minute = 0; minute < 5; minute++) {
            for (int i = 0; i < 100; i++) if (lines.ask("LegacyConnector", "again", minute * 60_000L + i) == Answer.SHOW_LAST) told++;
        }
        assertEquals(1, told);
    }
}
