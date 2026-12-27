package legacyconnector.v1_7_10.net.minecraft.client.resources;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * The {@code domainResourceManagers} of the game's own resource manager. In 1.7.10 every loaded pack, the mods' jars too, stood in the manager of each
 * of its domains, and mods walk them there: a resource manager can only be asked for a name, so a library that looks for files (GTNHLib for block
 * models) lists the packs. The modern game loads the jars itself, so the packs are put in when somebody looks: listing a jar's domains reads its whole
 * directory, which a start nobody looks in does not pay for. What a mod added or replaced stays as it is.
 */
public final class GamePackDomains extends HashMap<Object, Object> {
    private final transient Supplier<List<IResourcePack>> packs;
    private transient List<IResourcePack> shown;
    private transient boolean busy;

    /** {@code packs}: the packs the game loaded, lowest priority first. */
    public GamePackDomains(Supplier<List<IResourcePack>> packs) {
        this.packs = packs;
    }

    /** What stands there without a look at the game's packs. */
    Object present(Object domain) {
        return super.get(domain);
    }

    private synchronized void fill() {
        if (busy || packs == null) return; // a pack that looks here while it is asked for its domains
        busy = true;
        try {
            List<IResourcePack> now = packs.get();
            if (now.equals(shown)) return;
            Map<String, List<IResourcePack>> byDomain = new LinkedHashMap<>();
            for (IResourcePack pack : now) {
                try {
                    Set<?> domains = pack.getResourceDomains();
                    if (domains != null) for (Object d : domains) if (d instanceof String s) byDomain.computeIfAbsent(s, k -> new ArrayList<>()).add(pack);
                } catch (RuntimeException | LinkageError e) {
                    // a broken pack has no domains
                }
            }
            byDomain.forEach((domain, list) -> {
                Object there = super.get(domain);
                if (there == null) super.put(domain, there = new FallbackResourceManager(new legacyconnector.v1_7_10.net.minecraft.client.resources.data.IMetadataSerializer()));
                if (there instanceof FallbackResourceManager f) f.mcc$gamePacks(list);
            });
            shown = List.copyOf(now);
        } finally {
            busy = false;
        }
    }

    @Override
    public Object get(Object key) {
        fill();
        return super.get(key);
    }

    @Override
    public Object getOrDefault(Object key, Object other) {
        fill();
        return super.getOrDefault(key, other);
    }

    @Override
    public boolean containsKey(Object key) {
        fill();
        return super.containsKey(key);
    }

    @Override
    public boolean containsValue(Object value) {
        fill();
        return super.containsValue(value);
    }

    @Override
    public int size() {
        fill();
        return super.size();
    }

    @Override
    public boolean isEmpty() {
        fill();
        return super.isEmpty();
    }

    @Override
    public Set<Object> keySet() {
        fill();
        return super.keySet();
    }

    @Override
    public Collection<Object> values() {
        fill();
        return super.values();
    }

    @Override
    public Set<Map.Entry<Object, Object>> entrySet() {
        fill();
        return super.entrySet();
    }

    @Override
    public void forEach(BiConsumer<? super Object, ? super Object> action) {
        fill();
        super.forEach(action);
    }

    /** A mod clears the managers before a reload fills them again. */
    @Override
    public synchronized void clear() {
        super.clear();
        shown = null;
    }
}
