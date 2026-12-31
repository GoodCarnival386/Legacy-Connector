package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's maps are counted with the game's own, so that no two have one number. */
class MapNumbersTest {
    static class Counting extends ServerLevel {
        int free;

        Counting() {
            super(null, null, null, null, null, null, null, false, 0, null, false, null);
        }

        @Override
        public MapId getFreeMapId() {
            return new MapId(free++);
        }

        @Override
        public MapItemSavedData getMapData(MapId id) {
            try {
                return id.id() == 1 ? Allocated.of(MapItemSavedData.class) : null;
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void takenNumbersAreLeftOut() throws ReflectiveOperationException {
        var level = Allocated.of(Counting.class);
        level.free = 1;
        assertEquals(4, MapNumbers.next(level, Set.of(2, 3)::contains), "1 is a modern map, 2 and 3 are a mod's from an older world");
        assertEquals(5, MapNumbers.next(level, Set.of(2, 3)::contains));
    }
}
