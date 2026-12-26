package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** The weather step belongs to a dimension that has one of its own. */
class WeatherStepTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void theDimensionsOwnStepReplacesTheGames() throws ReflectiveOperationException {
        ServerLevel own = BlocksLevel.of(Map.of());
        ServerLevel other = BlocksLevel.of(Map.of());
        int[] steps = {0};
        ServerLevel[] started = {null};
        WeatherStep.register(net.neoforged.bus.api.BusBuilder.builder().build(), new WeatherStep.Own() {
            @Override
            public boolean step(ServerLevel level) {
                if (level != own) return false;
                steps[0]++;
                return true;
            }

            @Override
            public void start(ServerLevel level) {
                started[0] = level;
            }
        });
        assertTrue(WeatherStep.done(own));
        assertFalse(WeatherStep.done(other));
        assertEquals(1, steps[0]);
    }

    @Test
    void aViewWithoutALevelHasNoStep() {
        assertDoesNotThrow(() -> WeatherStep.run(null));
        assertDoesNotThrow(() -> WeatherStep.startFromData(null));
    }
}
