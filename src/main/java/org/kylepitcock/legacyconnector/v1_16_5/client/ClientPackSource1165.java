package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.VanillaPackResources;

/**
 * Forward stage A1, 1.16's {@code Minecraft.getClientPackSource()} ({@code getPackFinder()} in MCP names). Mods asked it for the game's own resource
 * pack ({@code getVanillaPack()}) to read vanilla assets. 1.20.5 dropped the getter: the game keeps that pack itself
 * ({@link Minecraft#getVanillaPackResources()}). The answer is one client pack source whose {@code getVanillaPack()} is the game's own pack (the
 * asset folder it is made with only feeds the copy it builds and never hands out).
 */
public final class ClientPackSource1165 {
    private static volatile ClientPackSource source;

    private ClientPackSource1165() {
    }

    public static ClientPackSource getClientPackSource(Minecraft minecraft) {
        ClientPackSource s = source;
        if (s == null) {
            synchronized (ClientPackSource1165.class) {
                s = source;
                if (s == null) source = s = new GameSource(minecraft);
            }
        }
        return s;
    }

    private static final class GameSource extends ClientPackSource {
        private final Minecraft minecraft;

        GameSource(Minecraft minecraft) {
            super(minecraft.gameDirectory.toPath().resolve("assets"), minecraft.directoryValidator());
            this.minecraft = minecraft;
        }

        @Override
        public VanillaPackResources getVanillaPack() {
            return minecraft.getVanillaPackResources();
        }
    }
}
