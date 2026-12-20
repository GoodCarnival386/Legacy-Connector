package org.kylepitcock.legacyconnector.mixin;

import java.util.zip.ZipFile;
import net.minecraft.server.packs.FilePackResources;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Puts back 1.20.1's {@code FilePackResources.getOrCreateZipFile()} (mixin-targets.tsv E row): the pack's zip, opened on first use and null when it
 * cannot be read, as before; 1.21.1 keeps it in the pack's shared zip access. Legacy mixins call it through a shadow to read entries the pack itself
 * does not list.
 */
@Mixin(value = FilePackResources.class, priority = 100)
public abstract class FilePackResourcesLegacy1201Mixin {
    @Shadow
    @Final
    private FilePackResources.SharedZipFileAccess zipFileAccess;

    public ZipFile getOrCreateZipFile() {
        return ((SharedZipFileAccessAccess) zipFileAccess).legacyconnector$zipFile();
    }
}
