package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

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

    static void clear() {
        FOLDERS.clear();
    }
}
