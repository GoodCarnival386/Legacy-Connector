package org.kylebeep.legacyconnector.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A held key is one press for a legacy mod: the skateboard's trick keys never came through behind the repeats of a held W (issue 704). */
class KeyRepeatsTest {
    /** One press and nine repeats leave one press; a second press adds one. */
    @Test
    void aHeldKeyIsOnePress() {
        int repeated = 0;
        int waiting = 0;
        repeated = KeyRepeats.after(repeated, ++waiting, false);
        for (int i = 0; i < 9; i++) repeated = KeyRepeats.after(repeated, ++waiting, true);
        assertEquals(1, waiting - repeated);
        repeated = KeyRepeats.after(repeated, ++waiting, false);
        assertEquals(2, waiting - repeated);
    }

    /** The game took every click (or dropped them for a screen): the old repeats are gone with them and do not hide the next press. */
    @Test
    void clicksTheGameTookTakeTheirRepeats() {
        assertEquals(0, KeyRepeats.after(9, 1, false));
        assertEquals(1, KeyRepeats.after(9, 1, true));
        assertEquals(0, KeyRepeats.after(9, 0, false));
    }
}
