package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.TickRateManager;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** {@code /tick freeze} and {@code /tick step} hold and move what the layer runs itself, as they do the game's own world tick. */
class WorldRunsTest {
    @Test
    void standsStillWhileFrozenAndRunsForEachStep() {
        TickRateManager rates = new TickRateManager();
        rates.tick();
        assertTrue(WorldRuns.now(rates));
        rates.setFrozen(true);
        rates.tick();
        assertFalse(WorldRuns.now(rates));
        rates.setFrozenTicksToRun(2);
        rates.tick();
        assertTrue(WorldRuns.now(rates), "the first step");
        rates.tick();
        assertTrue(WorldRuns.now(rates), "the second step");
        rates.tick();
        assertFalse(WorldRuns.now(rates));
        rates.setFrozen(false);
        rates.tick();
        assertTrue(WorldRuns.now(rates));
    }

    @Test
    void withoutALevelNothingIsHeld() {
        assertTrue(WorldRuns.now((Level) null));
    }
}
