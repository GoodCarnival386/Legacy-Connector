package org.kylebeep.legacyconnector.core.worldgen;

/**
 * A biome source that knows which source it is a copy of. TerraBlender fills every chunk's biomes from a {@code clone()} of the world's source
 * (its {@code MixinNoiseBasedChunkGenerator}), so whoever asks "is this the overworld's source" by identity gets "no" for the land and "yes" for
 * every other question (locate, spawn, a mod's own lookups). Implemented by a mixin; a clone takes the field along.
 */
public interface CopiedBiomeSource {
    /** The source this one was cloned from, itself when it is no copy. */
    Object legacyconnector$original();

    /** Whether {@code asked} is {@code source} or a copy of it. */
    static boolean same(Object source, Object asked) {
        return source == asked || asked instanceof CopiedBiomeSource copy && copy.legacyconnector$original() == source;
    }
}
