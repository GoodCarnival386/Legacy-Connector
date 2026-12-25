package org.kylebeep.legacyconnector.core.client;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;

/**
 * {@code SoundHandler.onResourceManagerReload(manager)} of 1.7.10 and 1.12.2 called by a mod: it read every {@code sounds.json} again and restarted the
 * engine, without a reload of the other resources. Mods call it once sound files they download or a player adds are there (a hero pack installed in a
 * running game). 1.21.1's sound manager learns its events and its files in a resource reload only.
 */
public final class SoundDefinitions {
    private SoundDefinitions() {}

    /** Reads the sounds of the game's packs again, now. On the render thread; nothing before the game has its sound manager. */
    public static void reread() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getSoundManager() == null || mc.getResourceManager() == null) return;
        reread(mc.getSoundManager(), mc.getResourceManager());
    }

    /**
     * The listener's own reload, start to end on this thread. The packs are looked at through a new manager: the game's asked them for their domains when it
     * was made, and a pack may have a new one since. It is not closed, the packs in it are the game's.
     */
    static void reread(PreparableReloadListener sounds, ResourceManager game) {
        ResourceManager now = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, game.listPacks().toList());
        sounds.reload(CompletableFuture::completedFuture, now, InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE, Runnable::run, Runnable::run).join();
    }
}
