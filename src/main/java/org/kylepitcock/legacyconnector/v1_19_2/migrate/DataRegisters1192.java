package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A Forge 1.18.2 / 1.19.2 deferred register on a built-in world generation registry ({@code DeferredRegister.create(Registry.STRUCTURE_SET_REGISTRY,
 * modid)}, placed features, configured features, biomes...). Those registries were built in code then and took entries like any other; since 1.19.3
 * they are data, and NeoForge fires no {@code RegisterEvent} for them, so the entries would never be made and every holder would stay empty. Here the
 * entry goes into the built-in registry stand-in ({@link BuiltinRegistries1192}, which turns it into a file of the layer's data pack): when the mod first
 * asks its holder for the value (a mod's static initializer often does, as on Forge, where the holder of a vanilla registry existed at once), else after
 * every mod's registration ran (common setup), as Forge filled the register in its registry event.
 */
public final class DataRegisters1192 {
    private DataRegisters1192() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.19.2");
    private static final List<DataHolder<?, ?>> PENDING = new ArrayList<>();
    /** The pending entries by key, for a lookup of the stand-in that asks for one before anything read its holder ({@link #makePending}). */
    private static final java.util.Map<ResourceKey<?>, DataHolder<?, ?>> BY_KEY = new java.util.HashMap<>();

    /** {@code register.register(name, supplier)} of a 1.18.2 / 1.19.2 jar. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static DeferredHolder register(DeferredRegister register, String name, Supplier supplier) {
        ResourceKey<? extends Registry<?>> registryKey = register.getRegistryKey();
        if (!BuiltinRegistries1192.isStandInKey(registryKey)) return legacyconnector.v1_20_1.ForgeApi1201.drRegister(register, name, supplier);
        ResourceKey key = ResourceKey.create((ResourceKey) registryKey, ResourceLocation.fromNamespaceAndPath(register.getNamespace(), name));
        DataHolder holder = new DataHolder(key, supplier);
        synchronized (PENDING) {
            PENDING.add(holder);
            BY_KEY.putIfAbsent(key, holder);
        }
        return holder;
    }

    /** Makes the entries no mod asked for yet (common setup: every mod's registration has run). */
    public static void install(IEventBus layerBus) {
        layerBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> flush());
    }

    static void flush() {
        List<DataHolder<?, ?>> all;
        synchronized (PENDING) {
            all = new ArrayList<>(PENDING);
            PENDING.clear();
            BY_KEY.clear();
        }
        for (DataHolder<?, ?> h : all) h.resolve(true);
    }

    /**
     * Makes the pending entry of {@code key}, if a deferred register holds one: the stand-in registry was asked for it by key (a mod reads its own placed
     * feature while it builds a biome, at the biome event). An entry whose supplier reads something not registered yet stays pending. False when no
     * deferred register holds the key or the entry could not be made.
     */
    static boolean makePending(ResourceKey<?> key) {
        DataHolder<?, ?> holder;
        synchronized (PENDING) {
            holder = BY_KEY.get(key);
        }
        return holder != null && holder.resolve() != null;
    }

    /** Test hook: forgets the pending entries. */
    static void reset() {
        synchronized (PENDING) {
            PENDING.clear();
            BY_KEY.clear();
        }
    }

    /** The holder of an entry made into the stand-in registry. */
    static final class DataHolder<R, T extends R> extends DeferredHolder<R, T> {
        private final Supplier<? extends T> supplier;
        private volatile Holder<R> made;
        private boolean failed;
        /** The supplier runs: a read of this same entry from inside it (through the stand-in's lookup) finds it not made yet instead of recursing. */
        private boolean making;

        DataHolder(ResourceKey<R> key, Supplier<? extends T> supplier) {
            super(key);
            this.supplier = supplier;
        }

        synchronized Holder<R> resolve() {
            return resolve(false);
        }

        /**
         * Makes the entry. A supplier that reads something not registered yet (the mod's own structure type, bound in its RegisterEvent) leaves the
         * entry pending until common setup ({@code last}), as Forge ran the supplier in the registry event, after the mod's other registers.
         */
        @SuppressWarnings("unchecked")
        synchronized Holder<R> resolve(boolean last) {
            if (made != null || failed || making) return made;
            making = true;
            try {
                T value = supplier.get();
                if (value == null) throw new NullPointerException("the supplier returned null");
                Registry<R> standIn = BuiltinRegistries1192.standIn(key.registryKey());
                made = BuiltinRegistries1192.register(standIn, key, (R) value);
            } catch (RuntimeException | LinkageError e) {
                if (!last && notYet(e)) {
                    LOG.debug("Legacy Connector: the {} entry {} waits for common setup: {}", key.registry(), key.location(), e.toString());
                    return null;
                }
                failed = true;
                LOG.warn("Legacy Connector: the {} entry {} could not be made: {}", key.registry(), key.location(), e.toString());
            } finally {
                making = false;
            }
            return made;
        }

        /** Whether the failure is a read of something registered later (an unbound deferred holder, a registry object not present yet). */
        private static boolean notYet(Throwable e) {
            for (Throwable t = e; t != null; t = t.getCause()) {
                String m = String.valueOf(t.getMessage());
                if (m.contains("unbound value") || m.contains("not present") || m.contains("not bound") || m.contains("not made yet")) return true;
                if (t.getCause() == t) break;
            }
            return false;
        }

        /** Pending entries count as bound: their holder is this one, which makes the entry on its first read. */
        @Override
        public boolean isBound() {
            return resolve() != null || !failed;
        }

        /** A pending entry is written by its key (it will be in the registry the reference is read from). */
        @Override
        public boolean canSerializeIn(net.minecraft.core.HolderOwner<R> owner) {
            Holder<R> h = resolve();
            return h == null || h.canSerializeIn(owner);
        }

        @Override
        public Holder<R> getDelegate() {
            Holder<R> h = resolve();
            if (h != null) return h;
            if (!failed) return this;
            throw new IllegalStateException("Legacy Connector: " + key.registry() + " entry " + key.location() + " was not made");
        }

        @Override
        @SuppressWarnings("unchecked")
        public T value() {
            Holder<R> h = resolve();
            if (h == null) throw new IllegalStateException("Legacy Connector: " + key.registry() + " entry " + key.location() + " is not made yet");
            return (T) h.value();
        }

        @Override
        public T get() {
            return value();
        }
    }
}
