package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AttackChecksTest {
    @Test
    void stopsAtTheFirstCancel() {
        List<Float> asked = new ArrayList<>();
        AttackChecks.add((victim, source, amount) -> {
            asked.add(amount);
            return amount > 5;
        });
        AttackChecks.add((victim, source, amount) -> {
            asked.add(-amount);
            return false;
        });
        assertFalse(AttackChecks.canceled(null, null, 1));
        assertTrue(AttackChecks.canceled(null, null, 9));
        assertEquals(List.of(1F, -1F, 9F), asked);
    }
}
