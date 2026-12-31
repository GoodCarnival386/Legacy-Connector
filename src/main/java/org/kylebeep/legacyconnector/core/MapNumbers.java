package org.kylebeep.legacyconnector.core;

import java.util.function.IntPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.maps.MapId;

/**
 * The numbers of maps ({@code map_<number>}). The old games counted all maps with {@code World.getUniqueDataId("map")}, the game's own and a mod's. A mod's map
 * data is kept apart from the modern maps now, but its item, its packets and the client still know it by the number alone, so both must come from one count.
 */
public final class MapNumbers {
    private MapNumbers() {}

    /** The next number that is neither a modern map's nor {@code taken} by data a mod saved (worlds from before this kept two counts). */
    public static synchronized int next(ServerLevel level, IntPredicate taken) {
        int number;
        do number = level.getFreeMapId().id(); while (level.getMapData(new MapId(number)) != null || taken.test(number));
        return number;
    }
}
