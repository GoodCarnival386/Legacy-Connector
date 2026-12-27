package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import oldmod.OldMachine;
import oldmod.OldSilo;
import oldmod.OldVeins;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A generator whose run is stopped leaves the fields of its mod as it found them. */
class StoppedRunTest {
    private static final StoppedRun STOP = new StoppedRun("the run");

    @BeforeEach
    void rest() {
        OldMachine.placing = OldMachine.everBuilt = false;
        OldMachine.target = null;
        OldMachine.rotation = 2;
        OldMachine.TORCHES.clear();
        OldMachine.KNOWN.clear();
        OldMachine.KNOWN.add("an older place");
    }

    private static void stopped(OldSilo silo) {
        assertSame(STOP, assertThrows(StoppedRun.class, () -> StoppedRun.generating(silo, () -> silo.generate(() -> {
            assertTrue(OldMachine.placing);
            assertEquals(1, silo.rooms.size());
            throw STOP;
        }))));
    }

    @Test
    void whatItSetsForTheTimeOfItsRunInAnotherClassGoesBack() {
        stopped(new OldSilo());
        assertFalse(OldMachine.placing);
        assertNull(OldMachine.target);
        assertEquals(2, OldMachine.rotation, "as it was before, not what the run would have left");
    }

    @Test
    void whatItCollectsForItsEndIsNotLeftToTheNextRun() {
        var silo = new OldSilo();
        stopped(silo);
        assertEquals(List.of(), OldMachine.TORCHES);
        assertTrue(silo.rooms.isEmpty());
        assertTrue(OldMachine.KNOWN.contains("an older place"), "a list that held something before the run is not emptied");
    }

    @Test
    void aSwitchThatWasOnBeforeStaysOn() {
        OldMachine.placing = true;
        stopped(new OldSilo());
        assertTrue(OldMachine.placing);
    }

    @Test
    void aRunThatEndsKeepsWhatItLeft() {
        var silo = new OldSilo();
        StoppedRun.generating(silo, () -> silo.generate(() -> { }));
        assertEquals(0, OldMachine.rotation);
        assertTrue(OldMachine.everBuilt);
        assertEquals(2, OldMachine.KNOWN.size());
    }

    @Test
    void theCodeTellsSwitchesFromNotes() {
        var names = Set.copyOf(GeneratorCode.of(new OldSilo()).switches().stream().map(java.lang.reflect.Field::getName).toList());
        assertEquals(Set.of("placing", "target", "rotation"), names);
        assertFalse(StoppedRun.placesVeins(new OldSilo()));
        assertTrue(StoppedRun.placesVeins(new OldVeins()), "a class of its own above the game's");
    }
}
