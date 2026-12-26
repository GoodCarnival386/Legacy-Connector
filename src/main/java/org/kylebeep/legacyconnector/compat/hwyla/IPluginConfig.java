package org.kylebeep.legacyconnector.compat.hwyla;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/** The options Waila plugins added. */
public interface IPluginConfig {
    Set<ResourceLocation> getKeys(String namespace);

    Set<ResourceLocation> getKeys();

    default boolean get(ResourceLocation key) {
        return get(key, false);
    }

    boolean get(ResourceLocation key, boolean defaultValue);
}
