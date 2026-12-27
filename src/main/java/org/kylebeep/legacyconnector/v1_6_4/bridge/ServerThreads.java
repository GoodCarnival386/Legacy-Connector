package org.kylebeep.legacyconnector.v1_6_4.bridge;

import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side;

/**
 * Minecraft 1.3 to 1.6.4 ran the server, integrated or dedicated, on a thread of the class {@code ThreadMinecraftServer}, and mods asked
 * {@code Thread.currentThread() instanceof ThreadMinecraftServer} for "is this the server's side". The thread has no class of its own now; the loader sends the
 * question here ({@code JavaCompatRedirects}).
 */
public final class ServerThreads {
    private ServerThreads() {}

    public static boolean isServerThread(Object thread) {
        if (!(thread instanceof Thread t)) return false;
        if (t == Thread.currentThread()) return FMLCommonHandler.instance().getEffectiveSide() == Side.SERVER;
        return t.getName().equals("Server thread");
    }
}
