package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.degraded.Degraded;

/** A call of a member 1.21.1 lacks that throws is in the report's list of missing members like one that answers a default. */
class ThrownSoftLink1201Test {
    private static long listed(String member) {
        Degraded.flushForReport();
        return Degraded.totals(Degraded.Category.SOFT_LINK, key -> key.contains(member))[0];
    }

    @Test
    void aThrownSoftLinkIsListedOnce() {
        String member = "lcThrownSoftLink";
        assertEquals(0, listed(member));
        for (int i = 0; i < 3; i++) assertThrows(SoftLinkException.class, () -> SoftLink1201Runtime.fail("net/minecraft/util/Mth." + member + "(I)I"));
        assertEquals(1, listed(member));
    }
}
