package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Set;
import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.NamedTag1171;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.Tag1171;

/**
 * Forge 36's {@code ForgeTagHandler} (removed in Forge 37 with the tag rewrite): a named tag of any registry, now a tag key of that registry
 * ({@link NamedTag1171}). An optional tag's default values (the {@code Set} of suppliers) are what the tag holds when no data pack defines it
 * ({@link OptionalTagDefaults1165}).
 */
public final class ForgeTagHandler1165 {
    private ForgeTagHandler1165() {
    }

    public static <T> Tag1171.Named<T> createOptionalTag(IForgeRegistry<T> registry, ResourceLocation name) {
        return NamedTag1171.of(registry.getRegistryKey(), name);
    }

    public static <T> Tag1171.Named<T> createOptionalTag(IForgeRegistry<T> registry, ResourceLocation name, Set<?> defaults) {
        return withDefaults(NamedTag1171.of(registry.getRegistryKey(), name), defaults);
    }

    public static <T> Tag1171.Named<T> createOptionalTag(ResourceLocation registryName, ResourceLocation name, Set<?> defaults) {
        return withDefaults(NamedTag1171.of(ResourceKey.<T>createRegistryKey(registryName), name), defaults);
    }

    private static <T> NamedTag1171<T> withDefaults(NamedTag1171<T> tag, Set<?> defaults) {
        OptionalTagDefaults1165.add(tag.key().registry(), tag.key().location(), defaults);
        return tag;
    }

    public static <T> Tag1171.Named<T> makeWrapperTag(IForgeRegistry<T> registry, ResourceLocation name) {
        return createOptionalTag(registry, name);
    }

    public static <T> Tag1171.Named<T> makeWrapperTag(ResourceLocation registryName, ResourceLocation name) {
        return NamedTag1171.of(ResourceKey.<T>createRegistryKey(registryName), name);
    }
}
