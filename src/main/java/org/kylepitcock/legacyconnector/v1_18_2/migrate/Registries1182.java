package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.kylepitcock.legacyconnector.v1_18_2.Registry1182;

/**
 * Forge 1.18.2 found registries by the class of their entries: {@code DeferredRegister.create(Block.class, modid)}, and a mod's own registry was made with
 * {@code makeRegistry(Thing.class, builder)}. Forge 41 dropped the class. The layer keeps the class of each registry a 1.18.2 mod makes and answers
 * {@code create(Class, modid)} with the register of the registry for that class (Minecraft's from the layer's table, mods' from {@link #makeRegistry}).
 */
public final class Registries1182 {
    private static final Map<Class<?>, ResourceKey<? extends Registry<?>>> MADE = new ConcurrentHashMap<>();

    private Registries1182() {}

    /** {@code register.makeRegistry(type, builder)}. */
    @SuppressWarnings({"rawtypes"})
    public static Supplier makeRegistry(DeferredRegister register, Class<?> type, Supplier builder) {
        MADE.put(type, register.getRegistryKey());
        return legacyconnector.v1_20_1.ForgeApi1201.makeRegistry(register, builder);
    }

    /** {@code DeferredRegister.create(type, modid)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static DeferredRegister create(Class<?> type, String modid) {
        ResourceKey key = keyOf(type);
        if (key == null) {
            throw new IllegalStateException("Legacy Connector: no registry for entries of " + type.getName() + " (DeferredRegister.create(Class, \"" + modid
                    + "\") of Forge 1.18.2; a mod's own registry is known once its makeRegistry(Class, ...) ran)");
        }
        return DeferredRegister.create(key, modid);
    }

    /** {@code RegistryObject.of(name, type, modid)} (also {@code ofOptional}): the holder of {@code name} in the registry of entries {@code type}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.neoforged.neoforge.registries.DeferredHolder holder(net.minecraft.resources.ResourceLocation name, Class<?> type, String modid) {
        ResourceKey key = keyOf(type);
        if (key == null) throw new IllegalStateException("Legacy Connector: no registry for entries of " + type.getName() + " (RegistryObject.of of Forge 1.18.2)");
        return net.neoforged.neoforge.registries.DeferredHolder.create(key, name);
    }

    /** Minecraft 1.18.2's {@code Registry.registerSimple(key, lifecycle, bootstrap)} (private; mods reach it through invoker mixins): 1.19.2's form, which had no lifecycle. */
    public static <T> net.minecraft.core.Registry<T> registerSimple(ResourceKey<? extends net.minecraft.core.Registry<T>> key, com.mojang.serialization.Lifecycle lifecycle,
            org.kylepitcock.legacyconnector.v1_19_2.migrate.RegistryBootstrap1192<T> bootstrap) {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.registerSimple(key, bootstrap);
    }

    /** Forge 1.18.2's {@code RegistryManager.getRegistry(Class)}: the registry of that entry class, or null when there is none (as Forge answered). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry managerRegistry(
            legacyconnector.v1_20_1.net.minecraftforge.registries.RegistryManager manager, Class<?> type) {
        ResourceKey key = keyOf(type);
        return key == null ? null : manager.getRegistry(key);
    }

    /** The registry whose entries are {@code type}: exactly that class first, then the closest registered super class. */
    static ResourceKey<? extends Registry<?>> keyOf(Class<?> type) {
        ResourceKey<? extends Registry<?>> made = MADE.get(type);
        if (made != null) return made;
        ResourceKey<? extends Registry<?>> known = Registry1182.keyOf(type);
        if (known != null) return known;
        for (Class<?> c = type.getSuperclass(); c != null && c != Object.class; c = c.getSuperclass()) {
            made = MADE.get(c);
            if (made != null) return made;
            known = Registry1182.keyOf(c);
            if (known != null) return known;
        }
        return null;
    }
}
