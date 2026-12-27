package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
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
        Level[] started = {null};
        var bus = net.neoforged.bus.api.BusBuilder.builder().build();
        WeatherStep.register(bus, new WeatherStep.Own() {
            @Override
            public boolean step(ServerLevel level) {
                if (level != own) return false;
                steps[0]++;
                return true;
            }

            @Override
            public void start(Level level) {
                started[0] = level;
            }
        });
        assertTrue(WeatherStep.done(own));
        assertFalse(WeatherStep.done(other));
        assertEquals(1, steps[0]);
        assertNull(started[0]);
        bus.post(new net.neoforged.neoforge.event.level.LevelEvent.Load(own));
        assertSame(own, started[0], "asked once, when the world loads");
    }

    @Test
    void aViewWithoutALevelHasNoStep() {
        assertDoesNotThrow(() -> WeatherStep.run(null));
        assertDoesNotThrow(() -> WeatherStep.startFromData(null));
    }
}
