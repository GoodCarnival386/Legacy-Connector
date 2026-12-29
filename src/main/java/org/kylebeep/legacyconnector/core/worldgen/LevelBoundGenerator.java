package org.kylebeep.legacyconnector.core.worldgen;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.BiomeSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A generator or biome source that holds its level (an old mod's chunk provider is made from its world). The game keeps generators in the registry of
 * dimensions: whatever still holds that registry after a world was left (an idle worker, a mod's static field) held every level through them (#744).
 */
public interface LevelBoundGenerator {
    /** A biome source that holds nothing of its level, but answers from another map until the level is there. */
    interface NeedsLevel {}

    /** {@code level} is closed, no chunk of it is made any more: forgets it and what was made from it. */
    void releaseLevel(ServerLevel level);

    /** Called once a level is closed. */
    static void closed(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        // A seeded generator's public getter can build a delegate even during shutdown.
        var biomes = generator instanceof SeededChunkGenerator seeded ? seeded.existingBiomeSource() : generator.getBiomeSource();
        if (generator instanceof LevelBoundGenerator bound) bound.releaseLevel(level);
        if (biomes instanceof LevelBoundGenerator bound) bound.releaseLevel(level);
    }

    /**
     * Whether this source's biomes come from its level's own world. The game starts the search for the strongholds' places in {@code ServerLevel}'s
     * constructor, on other threads and before the server knows the level: such a source had only its stand-in biome for as many of the 128 searches as
     * ran before that, so the places changed from start to start. They are searched once the level loads instead.
     */
    static boolean needsLevel(BiomeSource source) {
        return source instanceof LevelBoundGenerator || source instanceof LateBiomes.Source || source instanceof NeedsLevel;
    }

    /** When the server has stopped, not when its levels unload: chunks may still be finished and saved then. */
    static void register(IEventBus game) {
        // after the listeners that give a source its level and the biomes its mod makes (HIGHEST), before the mods' own world load event
        game.addListener(EventPriority.HIGH, LevelEvent.Load.class, e -> {
            if (e.getLevel() instanceof ServerLevel level && needsLevel(level.getChunkSource().getGenerator().getBiomeSource())) {
                level.getChunkSource().getGeneratorState().ensureStructuresGenerated();
            }
        });
        game.addListener(EventPriority.LOWEST, ServerStoppedEvent.class, e -> {
            for (ServerLevel level : e.getServer().getAllLevels()) closed(level);
        });
    }
}
