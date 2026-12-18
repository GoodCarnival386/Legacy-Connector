package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Set;
import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.NamedTag1171;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.Tag1171;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.TagCollection1171;

/**
 * Forge 36's {@code ForgeTagHandler} (removed in Forge 37 with the tag rewrite): a named tag of any registry, now a tag key of that registry
 * ({@link NamedTag1171}). The optional tag's default values (the {@code Set} of suppliers) are not added: the tag is whatever the data packs put in it.
 */
public final class ForgeTagHandler1165 {
    private ForgeTagHandler1165() {
    }

    public static <T> Tag1171.Named<T> createOptionalTag(IForgeRegistry<T> registry, ResourceLocation name) {
        return NamedTag1171.of(registry.getRegistryKey(), name);
    }

    public static <T> Tag1171.Named<T> createOptionalTag(IForgeRegistry<T> registry, ResourceLocation name, Set<?> defaults) {
        return createOptionalTag(registry, name);
    }

    public static <T> Tag1171.Named<T> createOptionalTag(ResourceLocation registryName, ResourceLocation name, Set<?> defaults) {
        return NamedTag1171.of(ResourceKey.<T>createRegistryKey(registryName), name);
    }

    public static <T> Tag1171.Named<T> makeWrapperTag(IForgeRegistry<T> registry, ResourceLocation name) {
        return createOptionalTag(registry, name);
    }

    public static <T> Tag1171.Named<T> makeWrapperTag(ResourceLocation registryName, ResourceLocation name) {
        return NamedTag1171.of(ResourceKey.<T>createRegistryKey(registryName), name);
    }

    // ---- custom tag types (round 10, fork A)
    /** The four registries whose tags 1.16 itself loaded (Forge 36's custom tag types are every other registry with tags). */
    private static final java.util.Set<ResourceLocation> STATIC_TAG_TYPES = java.util.Set.of(
            ResourceLocation.withDefaultNamespace("block"), ResourceLocation.withDefaultNamespace("item"),
            ResourceLocation.withDefaultNamespace("fluid"), ResourceLocation.withDefaultNamespace("entity_type"));

    /**
     * Forge 36's {@code ForgeTagHandler.getCustomTagTypeNames()}: the registries beyond the four of 1.16 whose tags are loaded. Since 1.18 every registry
     * has tags, so it is every other registry of the game (sorted, as Forge kept them).
     */
    public static java.util.Set<ResourceLocation> getCustomTagTypeNames() {
        java.util.Set<ResourceLocation> out = new java.util.TreeSet<>();
        for (ResourceLocation id : net.minecraft.core.registries.BuiltInRegistries.REGISTRY.keySet()) if (!STATIC_TAG_TYPES.contains(id)) out.add(id);
        return java.util.Collections.unmodifiableSet(out);
    }

    /** Forge 36's {@code ForgeTagHandler.getCustomTagTypes()}: those registries' tag collections, by registry name. */
    public static java.util.Map<ResourceLocation, TagCollection1171<?>> getCustomTagTypes() {
        java.util.Map<ResourceLocation, TagCollection1171<?>> out = new java.util.LinkedHashMap<>();
        for (ResourceLocation id : getCustomTagTypeNames()) out.put(id, TagCollection1171.of(ResourceKey.createRegistryKey(id)));
        return java.util.Collections.unmodifiableMap(out);
    }

    @SuppressWarnings("unused")
    private static <T> ResourceKey<? extends Registry<T>> key(ResourceLocation name) {
        return ResourceKey.createRegistryKey(name);
    }
}
