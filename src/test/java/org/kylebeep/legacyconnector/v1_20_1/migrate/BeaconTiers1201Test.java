package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A mod's beacon effects: stored into the 1.20.1 array, read by 1.21.1 from its list of holders (strings stand for the two here). */
class BeaconTiers1201Test {
    @Test
    void whatAModStoresIntoTheArrayIsReadFromTheList() {
        String[][] tiers = {{"speed"}, {"jump"}};
        List<List<String>> view = Round17Compat.liveTiers(tiers, e -> "holder:" + e);
        tiers[0] = new String[] {"speed", "night vision", null};
        tiers[1][0] = "resistance";
        assertEquals(List.of(List.of("holder:speed", "holder:night vision"), List.of("holder:resistance")), view);
    }

    @Test
    void theAcceptedEffectsFollowTheTiers() {
        String[][] tiers = {{"speed", "night vision"}};
        Set<String> accepted = new LinkedHashSet<>(List.of("holder:speed"));
        assertEquals(Set.of("holder:speed", "holder:night vision"), Round17Compat.holders(accepted, tiers, e -> "holder:" + e));
        assertNull(Round17Compat.holders(new LinkedHashSet<>(List.of("holder:speed", "holder:night vision")), tiers, e -> "holder:" + e), "nothing to change");
    }
}
