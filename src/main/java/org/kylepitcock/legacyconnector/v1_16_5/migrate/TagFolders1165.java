package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

/**
 * Forge 36's {@code RegistryBuilder.tagFolder(folder)}: the tags of a mod's own registry are read from {@code data/<ns>/tags/<folder>/}. NeoForge 21.1
 * reads a registry's tags only from the folder of its name ({@code Registries.tagsDirPath}: {@code tags/<registry ns>/<registry path>}), so a tag
 * file a mod (or any data pack written for it) put in the old folder named nothing. The registry's tag loader also reads the old folder
 * ({@code TagLoaderLegacyTags1165Mixin}); entries from NeoForge's folder follow the old folder's.
 */
public final class TagFolders1165 {
    private TagFolders1165() {}

    /** NeoForge's tag directory of a registry -> the old directory ({@code tags/<folder>}). */
    private static final Map<String, String> OLD = new ConcurrentHashMap<>();

    /** Records the folder a mod gave its registry; a folder that is already NeoForge's own (or none) is not recorded. */
    public static void register(ResourceKey<? extends Registry<?>> registry, String folder) {
        if (registry == null || folder == null) return;
        String f = folder.trim();
        while (f.startsWith("/")) f = f.substring(1);
        while (f.endsWith("/")) f = f.substring(0, f.length() - 1);
        if (f.isEmpty()) return;
        String old = "tags/" + f;
        String now = Registries.tagsDirPath(registry);
        if (old.equals(now) || isTagsDirOfAnother(old)) return;
        OLD.put(now, old);
    }

    /** The old directory the tag loader of {@code directory} also reads, or null. */
    public static String oldDirectory(String directory) {
        return directory == null ? null : OLD.get(directory);
    }

    /**
     * A folder that is a vanilla registry's own ({@code tags/block}, {@code tags/item}...) is not read a second time for the mod's registry: its
     * files are that registry's tags, never the mod's. NeoForge's tag folders keep the registry namespace ({@code tags/<ns>/<path>}) for others.
     */
    private static boolean isTagsDirOfAnother(String dir) {
        for (String vanilla : List.of("tags/block", "tags/item", "tags/fluid", "tags/entity_type", "tags/game_event", "tags/worldgen")) {
            if (dir.equals(vanilla) || dir.startsWith(vanilla + "/")) return true;
        }
        return false;
    }

    /** For tests. */
    static void clear() {
        OLD.clear();
    }
}
