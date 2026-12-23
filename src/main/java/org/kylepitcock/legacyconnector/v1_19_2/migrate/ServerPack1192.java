package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.io.File;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.client.resources.server.PackReloadConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

/** Up to 1.19.2 {@code ClientPackSource.setServerPack} took the server's (or the world's) resource pack into use; 1.21.1's {@code DownloadedPackSource} does. */
public final class ServerPack1192 {
    private ServerPack1192() {}

    public interface Host {
        CompletableFuture<Void> setServerPack(File file, PackSource source);
    }

    private static Pack pack;

    /** The old field {@code serverPack}: the pack being taken into use. */
    public static Pack serverPack(ClientPackSource source) {
        return pack;
    }

    /** The place of the old {@code Minecraft.delayTextureReload()} in the put-back: the game starts its one reload itself right after. */
    public static CompletableFuture<Void> reload(Minecraft minecraft) {
        return CompletableFuture.completedFuture(null);
    }

    /** Runs the put-back for every pack about to be used (in the order the game lists them). */
    public static void use(Minecraft minecraft, List<PackReloadConfig.IdAndPath> paths, List<Pack> packs, PackSource source) {
        Host host = (Host) ProbeClientGaps1192.clientPackSource(minecraft);
        for (int i = 0; i < packs.size(); i++) {
            pack = packs.get(i);
            // loadRequestedPacks walks the paths backwards
            File file = paths.size() == packs.size() ? paths.get(paths.size() - 1 - i).path().toFile() : null;
            host.setServerPack(file, source);
        }
        if (packs.isEmpty()) pack = null;
    }
}
