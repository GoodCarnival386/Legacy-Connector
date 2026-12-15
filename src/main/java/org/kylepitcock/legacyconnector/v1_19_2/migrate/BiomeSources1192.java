package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.List;
import java.util.stream.Stream;

/**
 * Runtime side of the loader's {@code BiomeSourceSuper1192Pass}: the biomes a 1.18.2 / 1.19.2 biome source handed to {@code BiomeSource}'s old
 * constructor (a stream or a list), kept by the source and answered from its {@code collectPossibleBiomes()}.
 */
public final class BiomeSources1192 {
    private BiomeSources1192() {}

    /** The old constructor's argument as a list (a stream is read once, as the old constructor did). */
    public static List<?> biomes(Object streamOrList) {
        if (streamOrList instanceof Stream<?> s) return s.distinct().toList();
        if (streamOrList instanceof List<?> l) return List.copyOf(l);
        return List.of();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Stream stream(List biomes) {
        return biomes == null ? Stream.empty() : biomes.stream();
    }
}
