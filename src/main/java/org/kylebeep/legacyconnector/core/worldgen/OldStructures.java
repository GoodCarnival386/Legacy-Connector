package org.kylebeep.legacyconnector.core.worldgen;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** A chunk generator that runs a legacy mod's own: the structures of the old game in its level are that generator's to place, no modern one places any. */
public interface OldStructures {
    default boolean placesOldStructures() {
        return true;
    }

    static boolean in(Level level) {
        if (!(level instanceof ServerLevel server) || server.getChunkSource() == null) return false;
        return server.getChunkSource().getGenerator() instanceof OldStructures own && own.placesOldStructures();
    }
}
