package org.kylebeep.legacyconnector.v1_14_4.migrate;

/** Members Minecraft 1.14.2 and 1.14.3 had under ids 1.14.4 gave up (stage Z0's call table names them). */
public final class Old1143 {
    private Old1143() {}

    /** {@code MinecraftServer.getLevelName()} of 1.14. */
    public static String levelName(net.minecraft.server.MinecraftServer server) {
        return server.getWorldData().getLevelName();
    }
}
