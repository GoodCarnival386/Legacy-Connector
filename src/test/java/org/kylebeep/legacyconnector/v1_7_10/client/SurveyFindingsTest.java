package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SurveyFindingsTest {
    @Test
    void aKnownFindingIsListedAndAnotherOfTheSameTypeStillCounts() {
        SurveyFindings f = new SurveyFindings();
        f.known(List.of("INVISIBLE@a:puff", "GONE@a:part"));
        assertFalse(f.add("a:puff", "INVISIBLE", ""));
        assertTrue(f.isEmpty());
        assertEquals("; known: INVISIBLE@a:puff; known but not seen: GONE@a:part", f.text());
        assertTrue(f.add("a:puff", "MISSING-TEXTURE", "a:textures/entity/puff.png"));
        assertEquals(1, f.size());
        assertTrue(f.text().startsWith(": a:puff(MISSING-TEXTURE a:textures/entity/puff.png); known: "), f.text());
    }

    @Test
    void aKnownEntryNamesTheStatus() {
        assertThrows(IllegalArgumentException.class, () -> new SurveyFindings().known(List.of("a:puff")));
    }
}
