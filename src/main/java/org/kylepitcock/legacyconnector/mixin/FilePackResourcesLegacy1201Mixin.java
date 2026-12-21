package org.kylepitcock.legacyconnector.mixin;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.function.Predicate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyPackReads1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Puts back the zip pack's legacy reads (mixin-targets.tsv E rows), so legacy mixins into them apply:
 * <ul>
 * <li>1.20.1's {@code getOrCreateZipFile()}: the pack's zip, opened on first use and null when it cannot be read; 1.21.1 keeps it in the pack's shared
 * zip access. Legacy mixins call it through a shadow to read entries the pack itself does not list.</li>
 * <li>1.19.2's {@code getResource(String)} (a stream, or FileNotFoundException), {@code hasResource(String)} and
 * {@code getResources(type, namespace, path, filter)} (the locations below a path, metadata files left out). 1.19.3 replaced them by suppliers and a
 * listing callback.</li>
 * </ul>
 * 1.21.1 asks the 1.19.2 reads only when a translated mixin hooks one of them ({@link LegacyPackReads1201}); otherwise its own reads run unchanged. A
 * hooked pack answers a path through hasResource and getResource, as 1.19.2's resource manager asked, and lists through getResources, each location's
 * content and metadata file read through getResource.
 */
@Mixin(value = FilePackResources.class, priority = 100)
public abstract class FilePackResourcesLegacy1201Mixin {
    @Shadow
    @Final
    private FilePackResources.SharedZipFileAccess zipFileAccess;

    @Shadow
    @Final
    private String prefix;

    public ZipFile getOrCreateZipFile() {
        return ((SharedZipFileAccessAccess) zipFileAccess).legacyconnector$zipFile();
    }

    protected InputStream getResource(String path) throws IOException {
        ZipFile zip = getOrCreateZipFile();
        ZipEntry entry = zip == null ? null : zip.getEntry(legacyconnector$prefixed(path));
        if (entry == null) throw new FileNotFoundException(path);
        return zip.getInputStream(entry);
    }

    protected boolean hasResource(String path) {
        ZipFile zip = getOrCreateZipFile();
        return zip != null && zip.getEntry(legacyconnector$prefixed(path)) != null;
    }

    public Collection<ResourceLocation> getResources(PackType type, String namespace, String path, Predicate<ResourceLocation> filter) {
        ZipFile zip = getOrCreateZipFile();
        if (zip == null) return Collections.emptySet();
        Enumeration<? extends ZipEntry> entries = zip.entries();
        List<ResourceLocation> found = new ArrayList<>();
        String base = legacyconnector$prefixed(type.getDirectory() + "/" + namespace + "/");
        String below = base + path + "/";
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) continue;
            String name = entry.getName();
            if (name.endsWith(".mcmeta") || !name.startsWith(below)) continue;
            ResourceLocation location = ResourceLocation.tryBuild(namespace, name.substring(base.length()));
            if (location != null && filter.test(location)) found.add(location);
        }
        return found;
    }

    @Unique
    private String legacyconnector$prefixed(String path) {
        return prefix.isEmpty() ? path : prefix + "/" + path;
    }

    @Inject(method = "getResource(Ljava/lang/String;)Lnet/minecraft/server/packs/resources/IoSupplier;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyRead(String path, CallbackInfoReturnable<IoSupplier<InputStream>> cir) {
        if (!LegacyPackReads1201.hooked()) return;
        cir.setReturnValue(hasResource(path) ? () -> getResource(path) : null);
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyList(PackType type, String namespace, String path, PackResources.ResourceOutput output, CallbackInfo ci) {
        if (!LegacyPackReads1201.hooked()) return;
        ci.cancel();
        for (ResourceLocation location : getResources(type, namespace, path, l -> true)) {
            String file = type.getDirectory() + "/" + location.getNamespace() + "/" + location.getPath();
            output.accept(location, () -> getResource(file));
            String meta = file + ".mcmeta";
            if (hasResource(meta)) output.accept(location.withPath(location.getPath() + ".mcmeta"), () -> getResource(meta));
        }
    }
}
