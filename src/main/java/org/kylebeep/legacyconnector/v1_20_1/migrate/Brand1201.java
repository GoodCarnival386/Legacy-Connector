package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.ClientBrandRetriever;
import net.minecraft.server.MinecraftServer;

/**
 * The brand a Forge mod reads from the game. Forge 1.13.2 to 1.20.1 answered "forge" on both sides (its {@code BrandingControl}); mods choose their code for the
 * loader by it and stop at a name they do not know, as NeoForge's is.
 */
public final class Brand1201 {
    private Brand1201() {}

    /** {@code ClientBrandRetriever.getClientModName}. */
    public static String client() {
        return forge(ClientBrandRetriever.getClientModName());
    }

    /** {@code MinecraftServer.getServerModName}. */
    public static String server(MinecraftServer server) {
        return forge(server.getServerModName());
    }

    /** A name another mod gave the game stays. */
    static String forge(String brand) {
        return "neoforge".equals(brand) ? "forge" : brand;
    }
}
