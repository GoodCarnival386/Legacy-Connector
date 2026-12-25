package org.kylebeep.legacyconnector.v1_12_2.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider.WorldSleepResult;
import org.junit.jupiter.api.Test;

/** What a modern bed does in a 1.12.2 dimension, by the provider's answer and the dimension type's bed_works. */
class DimensionBeds1122Test {
    @Test
    void theProvidersAnswerWinsWhereTheModernBedWouldDoSomethingElse() {
        // the Aether: nobody respawns, but beds are slept in
        assertEquals(DimensionBeds1122.Act.SLEEP, DimensionBeds1122.act(WorldSleepResult.ALLOW, false));
        assertEquals(DimensionBeds1122.Act.NOTHING, DimensionBeds1122.act(WorldSleepResult.DENY, false));
        assertEquals(DimensionBeds1122.Act.NOTHING, DimensionBeds1122.act(WorldSleepResult.DENY, true));
        assertEquals(DimensionBeds1122.Act.EXPLODE, DimensionBeds1122.act(WorldSleepResult.BED_EXPLODES, true));
        assertEquals(DimensionBeds1122.Act.VANILLA, DimensionBeds1122.act(WorldSleepResult.ALLOW, true));
        assertEquals(DimensionBeds1122.Act.VANILLA, DimensionBeds1122.act(WorldSleepResult.BED_EXPLODES, false));
    }
}
