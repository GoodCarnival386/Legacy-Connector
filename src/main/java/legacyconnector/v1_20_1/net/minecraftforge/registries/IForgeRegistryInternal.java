package legacyconnector.v1_20_1.net.minecraftforge.registries;

import net.minecraft.resources.ResourceLocation;

/**
 * Forge 1.20.1's internal registry view handed to registry callbacks. Callbacks may keep maps alongside a registry
 * ({@link #setSlaveMap}, read back with {@link #getSlaveMap}); they are kept per registry key, since the facade of one
 * vanilla registry may be made more than once.
 */
public interface IForgeRegistryInternal<V> extends IForgeRegistry<V> {
    /** The slave maps of each registry, by registry key. */
    java.util.Map<Object, java.util.Map<ResourceLocation, Object>> SLAVE_MAPS = new java.util.HashMap<>();

    default void setSlaveMap(ResourceLocation name, Object obj) {
        synchronized (SLAVE_MAPS) {
            SLAVE_MAPS.computeIfAbsent(slaveKey(this), k -> new java.util.HashMap<>()).put(name, obj);
        }
    }

    /** The map a callback stored under this name, null when there is none or it is not of that type. */
    default <T> T getSlaveMap(ResourceLocation name, Class<T> type) {
        Object value;
        synchronized (SLAVE_MAPS) {
            java.util.Map<ResourceLocation, Object> maps = SLAVE_MAPS.get(slaveKey(this));
            value = maps == null ? null : maps.get(name);
        }
        return type.isInstance(value) ? type.cast(value) : null;
    }

    private static Object slaveKey(IForgeRegistry<?> registry) {
        Object key = registry.getRegistryKey();
        return key != null ? key : registry;
    }
}
