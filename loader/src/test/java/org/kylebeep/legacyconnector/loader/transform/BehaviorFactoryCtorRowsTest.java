package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A factory class of 1.21.1 still has a no-argument constructor, so a {@code new} of it links: it needs a row or the object is no behaviour. */
class BehaviorFactoryCtorRowsTest {
    @Test
    void noArgumentBehavioursOf1192HaveFactoryRows() throws IOException {
        String table;
        try (InputStream in = getClass().getResourceAsStream("/legacyconnector/forward/1.19.2/mc-calls.tsv")) {
            table = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String name : List.of("AssignProfessionFromJobSite", "InteractWithDoor", "PlayTagWithOtherKids", "ReactToBell", "ResetRaidStatus", "RingBell",
                "SetRaidStatus", "SocializeAtBell", "StopAttackingIfTargetInvalid", "StopBeingAngryIfTargetDead", "UpdateActivityFromSchedule",
                "VillagerCalmDown", "WakeUp")) {
            assertTrue(table.contains("net/minecraft/world/entity/ai/behavior/" + name + "\t<init>\t()V\t"), name);
        }
    }
}
