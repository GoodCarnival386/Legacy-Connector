package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Minecraft 1.18.2's resource API (1.19 made {@code Resource} a plain record of a pack entry: no stream of its own to close, no location; listing answers
 * a map and filters by location). Forward stage B (mc-calls.tsv) sends the old calls here.
 */
public final class Resources1182 {
    private Resources1182() {}

    /** {@code resource.close()}: a 1.19+ resource holds no open stream (the mod closes the one {@code open()} gave it). */
    public static void close(Resource resource) {}

    /** {@code resourceManager.listResources(path, fileNameFilter)}: 1.18.2's filter saw the file name, the answer was the locations. */
    public static Collection<ResourceLocation> listResources(ResourceManager manager, String path, Predicate<String> filter) {
        return manager.listResources(path, location -> {
            String p = location.getPath();
            return filter.test(p.substring(p.lastIndexOf('/') + 1));
        }).keySet();
    }

    /** {@code resourceManager.hasResource(location)}. */
    public static boolean hasResource(ResourceManager manager, ResourceLocation location) {
        return manager.getResource(location).isPresent();
    }
}
