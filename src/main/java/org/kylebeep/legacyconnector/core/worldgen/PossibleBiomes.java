package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/**
 * The biomes a biome source names, with those of old mods added. The game numbers the features of a step in the order of this set, and a feature's number is
 * part of its seed: in another order the same world gets other trees, plants and ores. The old mods' biomes come out of maps whose keys hash by identity
 * (a {@code ResourceKey} does), in another order at every start, so they are put in the order of their names here.
 */
public final class PossibleBiomes {
    private static final Comparator<Holder<Biome>> BY_NAME = Comparator.comparing(h -> h.unwrapKey().map(k -> k.location().toString()).orElse("~"));

    private PossibleBiomes() {}

    /** {@code named} as they are, then the {@code added} ones by name. */
    public static Set<Holder<Biome>> with(Collection<Holder<Biome>> named, Collection<? extends Holder<Biome>> added) {
        Set<Holder<Biome>> all = new LinkedHashSet<>(named);
        added.stream().map(h -> (Holder<Biome>) h).sorted(BY_NAME).forEach(all::add);
        return java.util.Collections.unmodifiableSet(all);
    }
}
