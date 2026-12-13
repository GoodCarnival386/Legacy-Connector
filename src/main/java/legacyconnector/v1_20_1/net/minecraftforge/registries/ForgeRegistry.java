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
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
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
