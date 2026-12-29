package org.kylebeep.legacyconnector.core.worldgen;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A generator or biome source that holds its level (an old mod's chunk provider is made from its world). The game keeps generators in the registry of
 * dimensions: whatever still holds that registry after a world was left (an idle worker, a mod's static field) held every level through them (#744).
 */
public interface LevelBoundGenerator {
    /** {@code level} is closed, no chunk of it is made any more: forgets it and what was made from it. */
    void releaseLevel(ServerLevel level);

    /** Called once a level is closed. */
    static void closed(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        // asked before the generator lets go: one that is made per world (SeededChunkGenerator) would make itself again from the closed level to answer
        var biomes = generator.getBiomeSource();
        if (generator instanceof LevelBoundGenerator bound) bound.releaseLevel(level);
        if (biomes instanceof LevelBoundGenerator bound) bound.releaseLevel(level);
    }

    /** When the server has stopped, not when its levels unload: chunks may still be finished and saved then. */
    static void register(IEventBus game) {
        game.addListener(EventPriority.LOWEST, ServerStoppedEvent.class, e -> {
            for (ServerLevel level : e.getServer().getAllLevels()) closed(level);
        });
    }
}
