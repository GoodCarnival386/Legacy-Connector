package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.junit.jupiter.api.Test;

class GainedCalls1201Test {
    @Test
    void theModsValuesTakeTheirPlacesAndTheAddedOnesStay() {
        Object[][] seen = new Object[1][];
        Operation<String> game = args -> {
            seen[0] = args;
            return "done";
        };
        Object[] given = {"receiver", "level", 1F, 2F, true};
        Operation<String> old = GainedCalls1201.operation(game, given, "0,2,3");
        assertEquals("done", old.call("receiver", 5F, 6F));
        assertArrayEquals(new Object[] {"receiver", "level", 5F, 6F, true}, seen[0]);
        // called again: from what the game passed, not from the call before
        old.call("other", 2F, 2F);
        assertArrayEquals(new Object[] {"other", "level", 2F, 2F, true}, seen[0]);
        assertThrows(IllegalArgumentException.class, () -> old.call("receiver"));
    }
}
