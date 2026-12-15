package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

/**
 * A 1.18.2 / 1.19.2 resource pack class, reached through the methods it declares in the old form (the loader's {@code PackResources1192Pass} adds
 * this interface and the delegating methods; {@link PackResources1192} answers 1.21.1's {@code getResource}, {@code listResources} and
 * {@code getRootResource} from them).
 */
public interface LegacyPack1192 {
    /** The pack's old {@code getResource(type, id)}: the opened stream. */
    InputStream legacyconnector$open(PackType type, ResourceLocation id) throws IOException;

    /** The pack's old {@code hasResource(type, id)}. */
    boolean legacyconnector$has(PackType type, ResourceLocation id);

    /** The pack's old {@code getResources(type, namespace, path, ...)} with no depth limit and no filter. */
    Collection<ResourceLocation> legacyconnector$list(PackType type, String namespace, String path);

    /** The pack's old {@code getRootResource(name)}: the opened stream. */
    InputStream legacyconnector$root(String name) throws IOException;
}
