package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.validation.DirectoryValidator;

/**
 * 1.16's {@code ClientPackSource} (MCP {@code DownloadingPackFinder}; forward stage A1, mc-classes.tsv): the client's built-in packs and the server's
 * resource pack. 1.21.1 split it: {@link ClientPackSource} lists the built-in packs, {@link DownloadedPackSource} downloads, checks and applies server
 * packs through its queue. The game's own finder ({@code Minecraft.clientPackSource}, {@link ClientPackSource1165}) is one of these; a mod may make its
 * own (a subclass) and put it in that field and the repository's sources: the layer then answers the field with it
 * ({@link ClientPackSource1165#setClientPackSource}) and the repository keeps its real sources (adding this one would list the built-in packs twice,
 * {@code PackSources1165}).
 * <p>
 * The server pack operations go to the game's {@link DownloadedPackSource}: {@link #downloadAndSelectResourcePack} pushes the pack (the queue
 * downloads, checks the hash and reloads), {@link #setServerPack} pushes a local file, {@link #clearServerPack} drops them. 1.21.1 never asks a finder
 * to download (a server's pack request goes to the queue directly), so a subclass's own {@code downloadAndSelectResourcePack} is not called by the game.
 */
public class DownloadingPackFinder1165 extends ClientPackSource {
    /** 1.16's fields, by their names (mods read them by reflection). */
    private final File serverPackDir;
    private final AssetIndex1165 assetIndex;

    public DownloadingPackFinder1165(File serverPackDir, AssetIndex1165 assetIndex) {
        super(assetsPath(), validator());
        this.serverPackDir = serverPackDir;
        this.assetIndex = assetIndex;
    }

    private static Path assetsPath() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.gameDirectory.toPath().resolve("assets") : Path.of("assets").toAbsolutePath();
    }

    private static DirectoryValidator validator() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.directoryValidator() : new DirectoryValidator(path -> false);
    }

    /** The game's own vanilla pack (1.20.5 keeps it in the game, not in the source). */
    @Override
    public VanillaPackResources getVanillaPack() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.getVanillaPackResources() : super.getVanillaPack();
    }

    /** 1.16's download headers (user, game version, pack format). */
    public static Map<String, String> getDownloadHeaders() {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.GuiGaps1192.getDownloadHeaders();
    }

    /** 1.16's server pack download: replaces the server pack with the one at {@code url} ({@code hash}: its SHA-1, may be empty). */
    public CompletableFuture<?> downloadAndSelectResourcePack(String url, String hash) {
        DownloadedPackSource packs = packs();
        if (packs == null || url == null) return CompletableFuture.completedFuture(null);
        UUID id = UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8));
        try {
            packs.popAll();
            packs.pushPack(id, URI.create(url).toURL(), hash == null || hash.isEmpty() ? null : hash);
        } catch (MalformedURLException | IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
        return packs.waitForPackFeedback(id);
    }

    /** 1.16's {@code clearServerPack}: no server pack any more. */
    public void clearServerPack() {
        DownloadedPackSource packs = packs();
        if (packs != null) packs.popAll();
    }

    /** 1.16's {@code setServerPack}: {@code file} becomes the server pack (the source decoration is the queue's own since 1.20.3). */
    public CompletableFuture<Void> setServerPack(File file, PackSource source) {
        DownloadedPackSource packs = packs();
        if (packs == null || file == null) return CompletableFuture.completedFuture(null);
        UUID id = UUID.nameUUIDFromBytes(file.getAbsolutePath().getBytes(StandardCharsets.UTF_8));
        packs.popAll();
        packs.pushLocalPack(id, file.toPath());
        return packs.waitForPackFeedback(id);
    }

    private static DownloadedPackSource packs() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.getDownloadedPackSource() : null;
    }
}
