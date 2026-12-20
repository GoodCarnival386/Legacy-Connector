package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;

/**
 * {@code ReloadableResourceManager.registerReloadListener} called by a translated mod. Forge 1.16 to 1.20 mods often registered their client
 * loaders on the game's resource manager from {@code FMLClientSetupEvent}, which runs on a resource-reload worker thread while the first reload
 * runs; two such calls at once can corrupt the manager's listener list (ModernFix reports it as "registerReloadListener called on wrong thread").
 * Off the render thread the registration is handed to the game thread, which is where it happened in effect before (the listener joins the
 * next reload either way, since the running one has already taken its list).
 */
public final class ReloadListeners1201 {
    private ReloadListeners1201() {}

    public static void register(ReloadableResourceManager manager, PreparableReloadListener listener) {
        if (CLIENT && Client.offRenderThread()) {
            Client.later(() -> manager.registerReloadListener(listener));
            return;
        }
        manager.registerReloadListener(listener);
    }

    private static final boolean CLIENT = client();

    private static boolean client() {
        try {
            return net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Client classes, loaded only on the client. */
    private static final class Client {
        static boolean offRenderThread() {
            return net.minecraft.client.Minecraft.getInstance() != null && !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread();
        }

        static void later(Runnable task) {
            net.minecraft.client.Minecraft.getInstance().execute(task);
        }
    }
}
