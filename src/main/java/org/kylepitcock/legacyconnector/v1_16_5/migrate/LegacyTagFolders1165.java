package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagLoader;

/**
 * Forge 36's {@code RegistryBuilder.tagFolder(folder)}: the tags of a mod's own registry were read from {@code data/<ns>/tags/<folder>/} (Mekanism 1.16's
 * gases from {@code tags/gases}). 1.21.1 reads a registry's tags from {@code tags/<namespace>/<path>} only; the tag loader of such a registry reads the
 * legacy folder as well ({@code TagLoaderLegacyFolderMixin}), so the files the mod and the packs wrote for it still make its tags.
 */
public final class LegacyTagFolders1165 {
    /** 1.21.1 tag directory of a registry ({@code tags/mekanism/gas}) to its Forge 36 one ({@code tags/gases}). */
    private static final Map<String, String> FOLDERS = new ConcurrentHashMap<>();

    private LegacyTagFolders1165() {
    }

    /** Records a registry's Forge 36 tag folder (the folder as {@code tagFolder} took it, without {@code tags/}). */
    public static void register(ResourceKey<? extends Registry<?>> registry, String folder) {
        if (registry == null || folder == null || folder.isBlank()) return;
        String legacy = "tags/" + folder;
        String modern = Registries.tagsDirPath(registry);
        if (!legacy.equals(modern)) FOLDERS.put(modern, legacy);
    }

    /** The legacy directory the tag loader of {@code directory} also reads, or null. */
    public static String legacyFolder(String directory) {
        return directory == null || FOLDERS.isEmpty() ? null : FOLDERS.get(directory);
    }

    /** 1.21 made the vanilla tag folders singular ({@code tags/item}); 1.16 named them in the plural. */
    private static final Map<String, String> VANILLA_1_16 = Map.of(
            "tags/block", "tags/blocks", "tags/item", "tags/items", "tags/fluid", "tags/fluids", "tags/entity_type", "tags/entity_types");

    private static volatile java.lang.reflect.Field directoryField;

    private static String directory(TagLoader<?> loader) {
        try {
            java.lang.reflect.Field f = directoryField;
            if (f == null) {
                f = TagLoader.class.getDeclaredField("directory");
                f.setAccessible(true);
                directoryField = f;
            }
            return (String) f.get(loader);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }

    /** A 1.21.1 tag directory as 1.16 named it ({@code tags/items}, a mod registry's own {@code tags/<folder>}); others unchanged. */
    public static String legacyDirectory(String directory) {
        if (directory == null) return null;
        String v = VANILLA_1_16.get(directory);
        if (v != null) return v;
        String legacy = legacyFolder(directory);
        return legacy != null ? legacy : directory;
    }

    /** 1.16's {@code TagLoader.directory} of this loader ({@code tags/items}). */
    public static String tagLoaderDirectory(TagLoader<?> loader) {
        return legacyDirectory(directory(loader));
    }

    /** 1.16's {@code TagLoader.name}, the kind of the tags ({@code item}, {@code block}, {@code fluid}, {@code entity_type}; a mod registry: its folder). */
    public static String tagLoaderName(TagLoader<?> loader) {
        String d = directory(loader);
        String legacy = legacyFolder(d);
        if (VANILLA_1_16.containsKey(d) || legacy == null) return d.startsWith("tags/") ? d.substring(5) : d;
        return legacy.substring(legacy.lastIndexOf('/') + 1);
    }

    static void clear() {
        FOLDERS.clear();
    }
}
