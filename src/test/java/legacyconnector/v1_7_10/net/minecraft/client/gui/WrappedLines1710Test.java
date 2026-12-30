package legacyconnector.v1_7_10.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** FontRenderer.wrapFormattedStringToWidth of 1.7.10 begins each line with the format its line before ended in. */
class WrappedLines1710Test {
    @Test
    void aLineKeepsTheColourOfTheOneBefore() {
        var lines = new ArrayList<String>();
        for (String line : new String[] {"\u00a7c\u00a7lred", "still red", "\u00a7agreen", "green too"}) FontRenderer.mcc$addLine(lines, line);
        assertEquals(List.of("\u00a7c\u00a7lred", "\u00a7c\u00a7lstill red", "\u00a7c\u00a7l\u00a7agreen", "\u00a7agreen too"), lines);
    }
}
