package legacyconnector.v1_20_1.net.minecraftforge.registries;

import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import legacyconnector.v1_20_1.net.minecraftforge.registries.tags.ITagManager;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Forge 1.20.1's concrete registry class (mods cast {@code ForgeRegistries.X} to it for the numeric ids). The facade is {@link ForgeRegistryWrapper}. */
public abstract class ForgeRegistry<V> implements IForgeRegistryInternal<V> {
    public int getID(V value) {
        return mcc$registry().getId(value);
    }

    public int getID(ResourceLocation key) {
        return mcc$registry().getId(mcc$registry().get(key));
    }

    public V getValue(int id) {
        return mcc$registry().byId(id);
    }

    public ResourceLocation getKey(int id) {
        V v = mcc$registry().byId(id);
        return v == null ? null : mcc$registry().getKey(v);
    }

    /** {@code ForgeRegistry.addAlias(old, new)}: NeoForge keeps the aliases in the registry itself. */
    public void addAlias(ResourceLocation from, ResourceLocation to) {
        mcc$registry().addAlias(from, to);
    }

    /** The vanilla registry, or null while a data-driven one has no world to answer from. */
    protected Registry<V> mcc$registryOrNull() {
        try {
            return mcc$registry();
        } catch (IllegalStateException e) {
            return null;
        }
    }

    // Forge's ForgeRegistry declares the queries itself: mixins that shadow or inject into them (getValues, getKey, isEmpty) look for them in this class
    public boolean containsKey(ResourceLocation k) {
        Registry<V> r = mcc$registryOrNull();
        return r != null && r.containsKey(k);
    }

    public boolean containsValue(V value) {
        Registry<V> r = mcc$registryOrNull();
        return r != null && r.getKey(value) != null && r.containsKey(r.getKey(value));
    }

    public boolean isEmpty() {
        Registry<V> r = mcc$registryOrNull();
        return r == null || r.keySet().isEmpty();
    }

    public V getValue(ResourceLocation k) {
        Registry<V> r = mcc$registryOrNull();
        V v = r == null ? null : r.get(k);
        if (v == null && ((Object) getRegistryKey()) == org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantments.KEY) {
            // a vanilla or native enchantment: data-driven in 1.21.1, read from the registries of the running reload (recipes parse before any server exists)
            @SuppressWarnings("unchecked")
            V found = (V) org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantments.lookupLegacy(k);
            return found;
        }
        return v;
    }

    public ResourceLocation getKey(V value) {
        Registry<V> r = mcc$registryOrNull();
        ResourceLocation id = r == null ? null : r.getKey(value);
        // a wrapper of a data-driven (vanilla or native) enchantment is not an entry of the legacy registry: its own id answers
        if (id == null && value instanceof org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantment e) return e.wrappedId();
        return id;
    }

    public ResourceLocation getDefaultKey() {
        Registry<V> r = mcc$registryOrNull();
        return r instanceof net.minecraft.core.DefaultedRegistry<V> d ? d.getDefaultKey() : null;
    }

    public Optional<ResourceKey<V>> getResourceKey(V value) {
        Registry<V> r = mcc$registryOrNull();
        return r == null ? Optional.empty() : r.getResourceKey(value);
    }

    public Set<ResourceLocation> getKeys() {
        Registry<V> r = mcc$registryOrNull();
        return r == null ? Set.of() : Collections.unmodifiableSet(r.keySet());
    }

    public Collection<V> getValues() {
        Registry<V> r = mcc$registryOrNull();
        return r == null ? java.util.List.of() : r.stream().collect(Collectors.toList());
    }

    public Set<Map.Entry<ResourceKey<V>, V>> getEntries() {
        Registry<V> r = mcc$registryOrNull();
        Map<ResourceKey<V>, V> out = new LinkedHashMap<>();
        if (r != null) for (var e : r.entrySet()) out.put(e.getKey(), e.getValue());
        return Collections.unmodifiableSet(out.entrySet());
    }

    public Codec<V> getCodec() {
        return mcc$registry().byNameCodec();
    }

    public Optional<Holder.Reference<V>> getHolder(ResourceKey<V> k) {
        Registry<V> r = mcc$registryOrNull();
        return r == null ? Optional.empty() : r.getHolder(k);
    }

    public Optional<Holder.Reference<V>> getHolder(ResourceLocation location) {
        return getHolder(ResourceKey.create(getRegistryKey(), location));
    }

    public Optional<Holder.Reference<V>> getHolder(V value) {
        return getResourceKey(value).flatMap(this::getHolder);
    }

    public Iterator<V> iterator() {
        return getValues().iterator();
    }

    /** The registry's key, also while a data-driven registry has no world to answer from. */
    protected abstract ResourceKey<? extends Registry<V>> mcc$key();

    protected abstract ITagManager<V> mcc$tags();

    public ResourceKey<? extends Registry<V>> getRegistryKey() {
        return mcc$key();
    }

    public ResourceLocation getRegistryName() {
        return mcc$key().location();
    }

    public ITagManager<V> tags() {
        return mcc$tags();
    }

    @SuppressWarnings("unchecked")
    public void register(ResourceLocation k, V value) {
        // a plain Codec for a registry whose entries are MapCodecs now (global loot modifier serializers registered through the forge registry handle)
        value = (V) legacyconnector.v1_20_1.ForgeApi1201.legacyCodecValue(mcc$key(), value);
        if (mcc$registry() instanceof WritableRegistry<V> w) {
            // Forge's registry ignores the same object registered twice under one name (a mod registers the menu types its add-ons build, the add-on does too)
            if (w.containsKey(k) && w.get(k) == value) return;
            // a Forge override of a vanilla entry: NeoForge has none, the vanilla entry stays
            if (legacyconnector.v1_20_1.ForgeApi1201.vanillaOverride(w, k, value)) return;
            // a side-by-side copy registering an id its native build holds: the native entry stays
            if (legacyconnector.v1_20_1.ForgeApi1201.copyDuplicate(w, k)) return;
            try {
                Registry.register(w, k, value);
            } catch (IllegalStateException frozen) {
                // Forge's registries are open while mods construct; NeoForge's are frozen until RegisterEvent: queue the entry for that event
                if (!String.valueOf(frozen.getMessage()).contains("frozen")) throw frozen;
                synchronized (DEFERRED) {
                    DEFERRED.computeIfAbsent(mcc$key(), x -> new java.util.ArrayList<>()).add(new Object[] {k, value});
                }
            }
        } else throw new UnsupportedOperationException("The registry " + mcc$key().location() + " cannot be written directly");
    }

    /** Entries registered directly while their registry was frozen, per registry; {@link ForgeRegistryWrapper#flushDeferred} writes them. */
    static final Map<ResourceKey<?>, java.util.List<Object[]>> DEFERRED = new java.util.HashMap<>();

    /**
     * {@code register("name", value)}: Forge 1.20.1 completed a bare name with the active mod's namespace ({@code GameData.checkPrefix}), not
     * {@code minecraft}. A library that posts registry events to each mod with that mod's container active registers its users' items, menus,
     * particles and potions this way; under {@code minecraft:} they were never bound under the ids the mods read back.
     */
    public void register(String k, V value) {
        register(ResourceLocation.parse(k.contains(":") ? k : prefix() + ":" + k), value);
    }

    /** The namespace of the mod whose code is running (its container is the active one), else {@code minecraft} as Forge's fallback. */
    static String prefix() {
        try {
            String ns = legacyconnector.v1_20_1.net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.activeNamespace(net.neoforged.fml.ModLoadingContext.get());
            // no mod active: the layer's fallback is NeoForge's own container, where Forge would have used minecraft
            return ns == null || ns.isEmpty() || ns.equals("neoforge") ? "minecraft" : ns;
        } catch (RuntimeException e) {
            return "minecraft";
        }
    }

    public boolean isLocked() {
        return true;
    }

    public void unfreeze() {
    }

    public void freeze() {
    }

    @Override
    public abstract Registry<V> mcc$registry();
}
