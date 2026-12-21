package org.kylepitcock.legacyconnector.mixin;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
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
import org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ResourcePackFileNotFound1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16-1.19.2's read points of a zip pack, put back on 1.21.1's {@code FilePackResources} (mixin-targets.tsv E rows): {@code getResource(path)} (a
 * stream), {@code hasResource(path)} and {@code getResources(type, namespace, path, maxDepth, filter)} (the listing, with 1.18's depth and file name
 * filter); {@code getOrCreateZipFile()} is FilePackResourcesLegacy1201Mixin's. Legacy mixins inject into them (a connected-texture library serves a pack's overrides folder there).
 * When one applied to this class ({@link LegacyMixinPlugin#LEGACY_FILE_PACK}) 1.21.1's reads go through them: a file is the old stream when
 * {@code hasResource} says so, a listing is the old one, each file opened through {@code getResource}. Without one 1.21.1's code runs as it is.
 * Paths are inside the pack's overlay prefix, as 1.21.1 reads them.
 */
@Mixin(value = FilePackResources.class, priority = 100)
public abstract class FilePackResourcesLegacy1182Mixin {
    @Shadow
    @Final
    private FilePackResources.SharedZipFileAccess zipFileAccess;

    @Shadow
    protected abstract String addPrefix(String path);

    /** The pack's zip, as 1.18's {@code getOrCreateZipFile()} answered it (an IOException when it cannot be opened; the method is FilePackResourcesLegacy1201Mixin's). */
    private ZipFile legacyconnector$openZip() throws IOException {
        ZipFile zip = ((SharedZipFileAccessAccess) zipFileAccess).legacyconnector$zipFile();
        if (zip == null) throw new IOException("Can't open zip pack " + ((PackResources) (Object) this).packId());
        return zip;
    }

    /** 1.18 {@code getResource(path)}: the file's stream. */
    public InputStream getResource(String path) throws IOException {
        ZipFile zip = legacyconnector$openZip();
        ZipEntry entry = zip.getEntry(addPrefix(path));
        if (entry == null) throw new ResourcePackFileNotFound1165(new java.io.File(((PackResources) (Object) this).packId()), path);
        return zip.getInputStream(entry);
    }

    /** 1.18 {@code hasResource(path)}. */
    public boolean hasResource(String path) {
        try {
            return legacyconnector$openZip().getEntry(addPrefix(path)) != null;
        } catch (IOException e) {
            return false;
        }
    }

    /** 1.18 {@code getResources(type, namespace, path, maxDepth, filter)}: the files below a folder, the filter on their names (1.18's code). */
    public Collection<ResourceLocation> getResources(PackType type, String namespace, String path, int maxDepth, Predicate<String> filter) {
        ZipFile zip;
        try {
            zip = legacyconnector$openZip();
        } catch (IOException e) {
            return java.util.Collections.emptySet();
        }
        Enumeration<? extends ZipEntry> entries = zip.entries();
        List<ResourceLocation> out = new ArrayList<>();
        String base = addPrefix(type.getDirectory() + "/" + namespace + "/");
        String folder = base + path + "/";
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) continue;
            String name = entry.getName();
            if (name.endsWith(".mcmeta") || !name.startsWith(folder)) continue;
            String rest = name.substring(base.length());
            String[] parts = rest.split("/");
            if (parts.length >= maxDepth + 1 && filter.test(parts[parts.length - 1])) {
                ResourceLocation id = ResourceLocation.tryBuild(namespace, rest);
                if (id != null) out.add(id);
            }
        }
        return out;
    }

    @Inject(method = "getResource(Ljava/lang/String;)Lnet/minecraft/server/packs/resources/IoSupplier;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyRead(String path, CallbackInfoReturnable<IoSupplier<InputStream>> cir) {
        if (!Boolean.getBoolean(LegacyMixinPlugin.LEGACY_FILE_PACK)) return;
        cir.setReturnValue(hasResource(path) ? () -> getResource(path) : null);
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyListing(PackType type, String namespace, String path, PackResources.ResourceOutput output, CallbackInfo ci) {
        if (!Boolean.getBoolean(LegacyMixinPlugin.LEGACY_FILE_PACK)) return;
        // 1.18 listed at any depth (Integer.MAX_VALUE, as its resource manager asked) and every name
        for (ResourceLocation id : getResources(type, namespace, path, Integer.MAX_VALUE, name -> true)) {
            String file = type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath();
            output.accept(id, () -> getResource(file));
        }
        ci.cancel();
    }
}
