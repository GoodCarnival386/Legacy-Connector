package legacyconnector.v1_7_10.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 1.7.10: trackedEntities holds one entry per tracked entity, from addEntityToTracker until removeEntityFromAllTrackingPlayers. */
class EntityTrackerEntriesTest {
    @Test
    void theSetFollowsWhatIsTracked() {
        List<Integer> tracked = new ArrayList<>();
        Set<String> entries = EntityTracker.mcc$entriesOf(() -> List.copyOf(tracked), id -> "entry" + id);
        assertEquals(0, entries.size());
        tracked.add(4);
        tracked.add(7);
        assertEquals(Set.of("entry4", "entry7"), entries);
        for (String e : entries) tracked.remove(Integer.valueOf(4)); // untracking inside the loop does not break it
        assertEquals(Set.of("entry7"), entries);
        entries.add("own"); // a mod's own entry
        assertEquals(Set.of("entry7", "own"), entries);
        entries.remove("own");
        assertEquals(Set.of("entry7"), entries);
    }
}
