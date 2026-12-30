package org.kylebeep.legacyconnector.v1_6_4.bridge;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Up to Minecraft 1.2.5 single player had one world. A mod kept it ({@code ModLoader.getMinecraftInstance().theWorld}) and its in-game tick hook, a key or a GUI changed
 * it; here that object is the client's copy, which the server overwrites. So the client's world, used on the integrated server's thread, is the server's world of
 * that dimension, and a block such client code changes is changed on the server as well.
 */
public final class OneWorld125 {
    private OneWorld125() {}

    /** How deep the client thread is in a hook of such a mod in single player ({@link SharedStacks125#during}). */
    private static final ThreadLocal<int[]> HOOK = ThreadLocal.withInitial(() -> new int[1]);
    /** Whether an in-game hook ran at all: the mods take their world and player from there, and what they do before that finds none. */
    private static volatile boolean ran;

    static void enter() {
        HOOK.get()[0]++;
        ran = true;
    }

    static void exit() {
        HOOK.get()[0]--;
    }

    private static MinecraftServer server() {
        MinecraftServer server = Mc125Host.anySingleWorld() ? ServerLifecycleHooks.getCurrentServer() : null;
        return server == null || server.isDedicatedServer() ? null : server;
    }

    /** The level a view of the client's {@code level} stands for on this thread: the server's on the integrated server's thread, else {@code level}. */
    public static Level here(Level level) {
        MinecraftServer server = server();
        if (server == null || !server.isSameThread()) return level;
        Level own = server.getLevel(level.dimension());
        return own == null ? level : own;
    }

    /** The server's level when client code of such a mod is running, else null. */
    private static ServerLevel shared(World client) {
        if (HOOK.get()[0] == 0 || !(client.mcc$level() instanceof Level level)) return null;
        MinecraftServer server = server();
        return server == null || server.isSameThread() ? null : server.getLevel(level.dimension());
    }

    /** {@code setBlock} on the client's world; {@code flags} as they count there (after {@code editingBlocks}). */
    public static void wrote(World client, int x, int y, int z, Block block, int meta, int flags) {
        ServerLevel level = shared(client);
        if (level != null) level.getServer().execute(() -> World.mcc$wrap(level).setBlock(x, y, z, block, meta, flags));
    }

    /** {@code setBlockMetadataWithNotify} on the client's world: only while the server has the block the client had. */
    public static void wroteMeta(World client, int x, int y, int z, int meta, int flags) {
        ServerLevel level = shared(client);
        if (level == null) return;
        Block block = client.getBlock(x, y, z);
        level.getServer().execute(() -> {
            World world = World.mcc$wrap(level);
            if (world.getBlock(x, y, z) == block) world.setBlockMetadataWithNotify(x, y, z, meta, flags);
        });
    }

    /** Whether {@code level} is the world these mods know: the one the owner of this single-player game is in, once their hooks have seen it. */
    static boolean known(Level level) {
        if (!ran || !(level instanceof ServerLevel here)) return false;
        MinecraftServer server = server();
        if (server == null || here.getServer() != server || !server.isSameThread()) return false;
        for (var player : server.getPlayerList().getPlayers()) if (server.isSingleplayerOwner(player.getGameProfile())) return player.serverLevel() == level;
        return false;
    }
}
