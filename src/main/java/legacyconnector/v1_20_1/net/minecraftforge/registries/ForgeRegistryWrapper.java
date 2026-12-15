package legacyconnector.v1_20_1.net.minecraftforge.registries;

import java.util.Iterator;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import legacyconnector.v1_20_1.net.minecraftforge.registries.tags.IReverseTag;
import legacyconnector.v1_20_1.net.minecraftforge.registries.tags.ITag;
import legacyconnector.v1_20_1.net.minecraftforge.registries.tags.ITagManager;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * An {@link IForgeRegistry} answering from a vanilla registry. Static registries are bound directly; data-driven ones (biomes, enchantments in 1.21.1) are
 * looked up in the running server's registry access on every call.
 */
public final class ForgeRegistryWrapper<V> extends ForgeRegistry<V> {
    private final ResourceKey<? extends Registry<V>> key;
    private final Registry<V> fixed;

    /**
     * One wrapper per registry, as Forge had one {@code IForgeRegistry} per registry: mods compare them by identity. Placebo posts its registry events only
     * when {@code event.getForgeRegistry() == ForgeRegistries.ITEMS}; a new wrapper per call never matched, so every registration made through those
     * events (Apotheosis's potion items, ...) was silently skipped. The first wrapper made for a key (the {@code ForgeRegistries} constant) is the one.
     */
    private static final java.util.concurrent.ConcurrentHashMap<ResourceKey<?>, ForgeRegistryWrapper<?>> CANONICAL = new java.util.concurrent.ConcurrentHashMap<>();

    /** The wrapper of a registry: the same object for every call with that registry's key. */
    @SuppressWarnings("unchecked")
    public static <V> ForgeRegistryWrapper<V> of(Registry<V> registry) {
        java.util.Objects.requireNonNull(ForgeRegistries.ITEMS); // the ForgeRegistries constants are made first, so they are the canonical ones
        ForgeRegistryWrapper<?> known = CANONICAL.get(registry.key());
        if (known != null) return (ForgeRegistryWrapper<V>) known;
        new ForgeRegistryWrapper<>(registry);
        return (ForgeRegistryWrapper<V>) CANONICAL.get(registry.key());
    }

    public ForgeRegistryWrapper(Registry<V> registry) {
        this.fixed = registry;
        this.key = registry.key();
        CANONICAL.putIfAbsent(key, this);
    }

    public ForgeRegistryWrapper(ResourceKey<? extends Registry<V>> key) {
        this.fixed = null;
        this.key = key;
        CANONICAL.putIfAbsent(key, this);
    }

    @Override
    public Registry<V> mcc$registry() {
        if (fixed != null) return fixed;
        @SuppressWarnings("unchecked")
        Registry<V> builtin = (Registry<V>) net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(key.location());
        if (builtin != null) return builtin; // a registry of the layer or of a mod (static, not data driven)
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.registryAccess().registryOrThrow(key);
        throw new IllegalStateException("The registry " + key.location() + " is data driven and no world is loaded yet");
    }

    /** Handles of one registry are equal (mods key maps by registry handle: SuperMartijn642 corelib's {@code Registries.fromUnderlying}; RegisterEvent.getForgeRegistry creates a new handle per call). */
    @Override
    public boolean equals(Object o) {
        return o instanceof ForgeRegistryWrapper<?> w && w.key.equals(key);
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }

    @Override
    protected ResourceKey<? extends Registry<V>> mcc$key() {
        return key;
    }

    private Registry<V> registryOrNull() {
        return mcc$registryOrNull();
    }

    /** Writes the entries a mod registered directly while its registry was frozen (called from the RegisterEvent of that registry). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void flushDeferred(net.neoforged.neoforge.registries.RegisterEvent event) {
        java.util.List<Object[]> list;
        synchronized (DEFERRED) {
            list = DEFERRED.remove(event.getRegistryKey());
        }
        if (list == null) return;
        event.register((ResourceKey) event.getRegistryKey(), helper -> {
            for (Object[] e : list) {
                if (event.getRegistry().containsKey((ResourceLocation) e[0]) && event.getRegistry().get((ResourceLocation) e[0]) == e[1]) continue;
                if (legacyconnector.v1_20_1.ForgeApi1201.vanillaOverride(event.getRegistry(), (ResourceLocation) e[0], e[1])) continue;
                helper.register((ResourceLocation) e[0], e[1]);
            }
        });
    }

    // ---- tags --------------------------------------------------------------------------------------------------------------

    private final ITagManager<V> tags = new Tags();

    @Override
    protected ITagManager<V> mcc$tags() {
        return tags;
    }

    private final class Tags implements ITagManager<V> {
        @Override
        public ITag<V> getTag(TagKey<V> name) {
            return new TagView(name);
        }

        @Override
        public Optional<IReverseTag<V>> getReverseTag(V value) {
            return getHolder(value).map(h -> new IReverseTag<V>() {
                @Override
                public Stream<TagKey<V>> getTagKeys() {
                    return h.tags();
                }

                @Override
                public boolean containsTag(TagKey<V> k) {
                    return h.is(k);
                }
            });
        }

        @Override
        public boolean isKnownTagName(TagKey<V> name) {
            Registry<V> r = registryOrNull();
            return r != null && r.getTag(name).isPresent();
        }

        @Override
        public Stream<ITag<V>> stream() {
            return getTagNames().map(this::getTag);
        }

        @Override
        public Stream<TagKey<V>> getTagNames() {
            Registry<V> r = registryOrNull();
            return r == null ? Stream.empty() : r.getTagNames();
        }

        @Override
        public TagKey<V> createTagKey(ResourceLocation location) {
            return TagKey.create(key, location);
        }

        @Override
        public TagKey<V> createOptionalTagKey(ResourceLocation location, Set<? extends Supplier<V>> defaults) {
            return createTagKey(location);
        }

        @Override
        public void addOptionalTagDefaults(TagKey<V> name, Set<? extends Supplier<V>> defaults) {
        }

        @Override
        public Iterator<ITag<V>> iterator() {
            return stream().iterator();
        }
    }

    private final class TagView implements ITag<V> {
        private final TagKey<V> tag;

        TagView(TagKey<V> tag) {
            this.tag = tag;
        }

        private Stream<V> values() {
            Registry<V> r = registryOrNull();
            if (r == null) return Stream.empty();
            return r.getTag(tag).map(HolderSet.Named::stream).orElseGet(Stream::empty).map(Holder::value);
        }

        @Override
        public TagKey<V> getKey() {
            return tag;
        }

        @Override
        public Stream<V> stream() {
            return values();
        }

        @Override
        public boolean isEmpty() {
            return values().findAny().isEmpty();
        }

        @Override
        public int size() {
            return (int) values().count();
        }

        @Override
        public boolean contains(V value) {
            return getHolder(value).map(h -> h.is(tag)).orElse(false);
        }

        @Override
        public Optional<V> getRandomElement(RandomSource random) {
            var list = values().toList();
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(random.nextInt(list.size())));
        }

        @Override
        public Iterator<V> iterator() {
            return values().iterator();
        }
    }
}
