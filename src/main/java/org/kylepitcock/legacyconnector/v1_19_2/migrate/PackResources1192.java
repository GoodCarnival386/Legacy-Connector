package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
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
}
