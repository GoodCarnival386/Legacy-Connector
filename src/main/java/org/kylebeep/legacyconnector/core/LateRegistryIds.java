package org.kylebeep.legacyconnector.core;

import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/**
 * Entries registered after the game closed its registries (a 1.13.2 to 1.20.1 mod that registers in its common setup, or later). NeoForge notes the ids of each
 * synchronised registry once, when loading ends, and gives a registry exactly those back whenever a client leaves a world: a later entry kept its value but lost
 * its number, and the next world's recipe packet could not be written ("Can't find id for ..."). Such entries get a place after the noted ones.
 */
public final class LateRegistryIds {
    private LateRegistryIds() {}

    /** Adds what {@code registry} has beyond {@code ids}, in the order of the numbers it has now. */
    public static <T> void complete(Int2ObjectSortedMap<ResourceLocation> ids, Registry<T> registry) {
        if (registry.size() <= ids.size()) return;
        Set<ResourceLocation> noted = new HashSet<>(ids.values());
        List<ResourceLocation> late = new ArrayList<>();
        for (ResourceLocation key : registry.keySet()) if (!noted.contains(key)) late.add(key);
        late.sort(Comparator.<ResourceLocation>comparingInt(key -> {
            int id = registry.getId(registry.get(key));
            return id < 0 ? Integer.MAX_VALUE : id;
        }).thenComparing(ResourceLocation::compareNamespaced));
        int next = ids.isEmpty() ? 0 : ids.lastIntKey() + 1;
        for (ResourceLocation key : late) ids.put(next++, key);
    }
}
