package org.kylebeep.legacyconnector.compat.mods.buildcraft;

import legacyconnector.v1_7_10.net.minecraft.world.ChunkCache;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** The key of BuildCraft 3.1.x's table of pipes: 1 for the client's world, an even number for each of the server's (see the loader's {@code BuildCraftWorlds125}). */
public final class WorldSides {
    private WorldSides() {}

    public static long of(Object world) {
        if (world instanceof ChunkCache c && c.worldObj != null) world = c.worldObj;
        if (world instanceof World w) return w.isRemote ? 1 : World.mcc$get$provider(w).dimensionId * 2L;
        // a view without a world: a renderer's on the client, a path or collision lookup's on the server's thread (taken for the overworld)
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread() ? 0 : 1;
    }
}
