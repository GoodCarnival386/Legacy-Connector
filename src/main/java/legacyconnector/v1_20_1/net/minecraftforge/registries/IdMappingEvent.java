package legacyconnector.v1_20_1.net.minecraftforge.registries;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;

/**
 * Forge 1.20.1's "numeric ids may have changed" event, on the game bus: after a world's or a server's ids were loaded ({@code isFrozen} false) and after
 * the game went back to its own ({@code isFrozen} true, no registries). NeoForge kept the class but posts it only while mods load, when its game bus is
 * still shut down, so no listener ever got it; {@code IdMappings1201} posts this one where Forge did. Mods refresh what they keep per numeric id or per
 * world in it (recipe managers, lookup caches, maps of vanilla blocks).
 */
public class IdMappingEvent extends Event {
    private final Map<ResourceLocation, ImmutableList<ModRemapping>> remaps = new HashMap<>();
    private final ImmutableSet<ResourceLocation> keys;
    private final boolean isFrozen;

    public IdMappingEvent(Map<ResourceLocation, Map<ResourceLocation, IdRemapping>> remaps, boolean isFrozen) {
        this.isFrozen = isFrozen;
        remaps.forEach((registry, changed) -> {
            List<ModRemapping> list = new ArrayList<>();
            changed.forEach((key, ids) -> list.add(new ModRemapping(registry, key, ids.currId(), ids.newId())));
            list.sort(Comparator.comparingInt(m -> m.newId));
            this.remaps.put(registry, ImmutableList.copyOf(list));
        });
        this.keys = ImmutableSet.copyOf(this.remaps.keySet());
    }

    /** The registries whose ids were loaded, also those in which none changed. */
    public ImmutableSet<ResourceLocation> getRegistries() {
        return keys;
    }

    /** The changed ids of a registry, by new id; {@code null} for a registry that is not among {@link #getRegistries} (as in Forge). */
    public ImmutableList<ModRemapping> getRemaps(ResourceLocation registry) {
        return remaps.get(registry);
    }

    public boolean isFrozen() {
        return isFrozen;
    }

    /** One entry whose id changed. */
    public static class ModRemapping {
        public final ResourceLocation registry;
        public final ResourceLocation key;
        public final int oldId;
        public final int newId;

        private ModRemapping(ResourceLocation registry, ResourceLocation key, int oldId, int newId) {
            this.registry = registry;
            this.key = key;
            this.oldId = oldId;
            this.newId = newId;
        }
    }

    public record IdRemapping(int currId, int newId) {
    }
}
