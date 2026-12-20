package legacyconnector.v1_20_1.net.minecraftforge.resource;

import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.repository.PackSource;

/**
 * Forge 1.20.1's {@code PathPackResources}, backed by the NeoForge 1.21.1 secure-jar root.
 *
 * <p>Palladium 4.5.10 wraps this type and reads both {@link #getSource()} and
 * {@link #isBuiltin()} from its parent, so both values must be preserved by this facade.
 */
public class PathPackResources extends net.minecraft.server.packs.PathPackResources {
    /** Forge 1.20.1's logger of this class (mods' mixins into it shadow it). */
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private final Path source;
    private final boolean builtin;
    /** The mod file this pack reads, when it is a mod's own pack (Forge 36-37's {@code ModFileResourcePack}); null otherwise. */
    private net.neoforged.fml.loading.moddiscovery.ModFile modFile;
    /**
     * Forge 1.19.2-1.20.1's index of this pack's files (mods' mixins shadow it). 1.21.1 packs keep no index, so it never caches
     * ({@link ResourceCacheManager#shouldUseCache()}).
     */
    private final ResourceCacheManager cacheManager = new ResourceCacheManager(true, "indexModPackCachesOnThread",
            (packType, namespace) -> resolve(packType.getDirectory(), namespace).toAbsolutePath());

    public PathPackResources(String packId, Path source) {
        this(packId, true, source);
    }

    public PathPackResources(String packId, boolean isBuiltin, Path source) {
        super(new PackLocationInfo(
                packId,
                Component.literal(packId),
                isBuiltin ? PackSource.BUILT_IN : PackSource.DEFAULT,
                Optional.empty()),
                java.util.Objects.requireNonNull(source, "source"));
        this.source = source;
        this.builtin = isBuiltin;
    }

    /** A mod's own pack opened at the location the game asks for (the layer's {@code createPackForMod} for NeoForge's mod packs). */
    public PathPackResources(PackLocationInfo location, boolean isBuiltin, Path source) {
        super(location, java.util.Objects.requireNonNull(source, "source"));
        this.source = source;
        this.builtin = isBuiltin;
    }

    /**
     * Forge 36-37's {@code new ModFileResourcePack(modFile)}: Forge 38 turned the mod file pack into this class (the loader maps the old class here), named
     * after the file as the old pack was, reading the file's jar root.
     */
    public PathPackResources(net.neoforged.fml.loading.moddiscovery.ModFile modFile) {
        this(modFile.getFileName(), true, modFile.getSecureJar().getRootPath());
        this.modFile = modFile;
    }

    /** Forge 36-37's {@code ModFileResourcePack.getModFile()}: the mod file of a mod's own pack, null for other packs. */
    public net.neoforged.fml.loading.moddiscovery.ModFile getModFile() {
        return modFile;
    }

    /** Records the mod file of a mod's own pack (the layer's {@code createPackForMod}). */
    public PathPackResources withModFile(net.neoforged.neoforgespi.locating.IModFile file) {
        if (file instanceof net.neoforged.fml.loading.moddiscovery.ModFile mf) this.modFile = mf;
        return this;
    }

    /** Forge's accessor used by legacy mods; returns the actual root containing assets and data. */
    public Path getSource() {
        return source;
    }

    /**
     * Forge 1.20.1's path resolver. Palladium 4.5.10 uses a Mixin invoker for this
     * protected method when wrapping a mod pack. The 1.21.1 vanilla superclass no
     * longer declares it, so the compatibility facade must keep the legacy method
     * on this concrete class for that invoker to bind.
     *
     * <p>Each argument is a path component (and may itself contain slash-separated
     * directories), matching Forge 1.20.1's implementation.
     */
    protected Path resolve(String... paths) {
        Path resolved = getSource();
        for (String path : paths) {
            resolved = resolved.resolve(path);
        }
        return resolved;
    }

    /*
     * Forge 1.20.1 declared these on this class (mods' mixins inject into them, and Mixin only finds methods the target declares itself). The 1.21.1 vanilla
     * superclass reads the same root, so each one is the superclass's own answer.
     */

    @Override
    public net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> getRootResource(String... paths) {
        return super.getRootResource(paths);
    }

    @Override
    public net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> getResource(net.minecraft.server.packs.PackType type,
            net.minecraft.resources.ResourceLocation location) {
        return super.getResource(type, location);
    }

    @Override
    public void listResources(net.minecraft.server.packs.PackType type, String namespace, String path,
            net.minecraft.server.packs.PackResources.ResourceOutput output) {
        super.listResources(type, namespace, path, output);
    }

    @Override
    public java.util.Set<String> getNamespaces(net.minecraft.server.packs.PackType type) {
        return super.getNamespaces(type);
    }

    /** Forge 1.20.1's split of a location into path elements: the pack type's folder, the namespace, then the path's parts. */
    private static String[] getPathFromLocation(net.minecraft.server.packs.PackType type, net.minecraft.resources.ResourceLocation location) {
        String[] parts = location.getPath().split("/");
        String[] result = new String[parts.length + 2];
        result[0] = type.getDirectory();
        result[1] = location.getNamespace();
        System.arraycopy(parts, 0, result, 2, parts.length);
        return result;
    }

    /** Retains Forge 1.20.1's explicit builtin flag for wrappers such as Palladium's ModResourcePack. */
    public boolean isBuiltin() {
        return builtin;
    }
}
