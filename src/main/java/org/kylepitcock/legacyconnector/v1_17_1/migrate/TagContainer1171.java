package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Minecraft 1.17's {@code TagContainer} ({@code level.getTagManager()}, {@code SerializationTags.getInstance()}): the tag collections of every registry.
 * The stand-in reads the host registries.
 */
public class TagContainer1171 {
    static final TagContainer1171 HOST = new TagContainer1171();

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> TagCollection1171<T> getOrEmpty(ResourceKey<? extends Registry<T>> registry) {
        return TagCollection1171.of((ResourceKey) registry);
    }

    public <T> TagCollection1171<T> get(ResourceKey<? extends Registry<T>> registry) {
        return getOrEmpty(registry);
    }

    public <T, E extends Exception> Tag1171<T> getTagOrThrow(ResourceKey<? extends Registry<T>> registry, ResourceLocation name,
            Function<ResourceLocation, E> error) throws E {
        Tag1171<T> t = getOrEmpty(registry).getTag(name);
        if (t == null) throw error.apply(name);
        return t;
    }

    public <T, E extends Exception> ResourceLocation getIdOrThrow(ResourceKey<? extends Registry<T>> registry, Tag1171<T> tag,
            java.util.function.Supplier<E> error) throws E {
        ResourceLocation id = getOrEmpty(registry).getId(tag);
        if (id == null) throw error.get();
        return id;
    }

    /** 1.17 bound the client's received tags globally; the host binds its own. */
    public void bindToGlobal() {
    }
}
