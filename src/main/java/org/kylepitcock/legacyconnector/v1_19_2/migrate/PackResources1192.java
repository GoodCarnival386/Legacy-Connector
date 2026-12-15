package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

/**
 * {@code PackResources} up to 1.19.2: {@code getResource(type, id)} opened the stream, {@code hasResource(type, id)} asked first. Since 1.19.3
 * {@code getResource} answers a supplier, or null when the pack has no such file (forward stage C).
 */
public final class PackResources1192 {
    private PackResources1192() {}

    public static boolean hasResource(PackResources pack, PackType type, ResourceLocation id) {
        return pack.getResource(type, id) != null;
    }

    public static InputStream getResource(PackResources pack, PackType type, ResourceLocation id) throws IOException {
        IoSupplier<InputStream> supplier = pack.getResource(type, id);
        if (supplier == null) throw new FileNotFoundException(type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath() + " in " + pack.packId());
        return supplier.get();
    }
    // ---- a 1.18.2 / 1.19.2 pack class (LegacyPack1192): 1.21.1's methods answered from its old ones

    private static final Predicate<Object> ANY = x -> true;

    /** The filter handed to an old {@code getResources}: every name (1.18.2: file names; 1.19.2: locations). */
    @SuppressWarnings("rawtypes")
    public static Predicate any() {
        return ANY;
    }

    /** 1.21.1 {@code getResource(type, id)}: a supplier opening the file, or null when the pack has none. */
    public static IoSupplier<InputStream> resource(Object pack, PackType type, ResourceLocation id) {
        LegacyPack1192 p = (LegacyPack1192) pack;
        return p.legacyconnector$has(type, id) ? () -> p.legacyconnector$open(type, id) : null;
    }

    /** 1.21.1 {@code listResources(type, namespace, path, output)}: every file the old listing names. */
    public static void listResources(Object pack, PackType type, String namespace, String path, PackResources.ResourceOutput output) {
        LegacyPack1192 p = (LegacyPack1192) pack;
        Collection<ResourceLocation> ids = p.legacyconnector$list(type, namespace, path);
        if (ids == null) return;
        for (ResourceLocation id : ids) output.accept(id, () -> p.legacyconnector$open(type, id));
    }

    /** 1.21.1 {@code getRootResource(path...)}: the old pack opened the file by its name, or threw when it had none. */
    public static IoSupplier<InputStream> root(Object pack, String[] path) {
        LegacyPack1192 p = (LegacyPack1192) pack;
        String name = String.join("/", path);
        try (InputStream in = p.legacyconnector$root(name)) {
            if (in == null) return null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
        return () -> p.legacyconnector$root(name);
    }
}
