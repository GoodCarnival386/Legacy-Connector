package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tells the world listeners of old mods (1.7.10's {@code IWorldAccess}, 1.12.2's {@code IWorldEventListener}) of block changes. Both games told them of every
 * change, whoever made it: a mod through its world, the game, or another mod. A mod that remembers blocks (which are soft, which are ore) forgets them on
 * that word alone, so the levels' own notice ({@code Level.sendBlockUpdated}) passes it on.
 */
public final class BlockChangeTells {
    private BlockChangeTells() {}

    /** One version's way to its listeners. */
    @FunctionalInterface
    public interface Teller {
        void changed(Level level, BlockPos pos, BlockState before, BlockState after, int flags);
    }

    /** Empty until a mod adds its first listener. */
    private static volatile Teller[] tellers = {};

    /** How deep this thread is in notices whose listeners were told already. */
    private static final ThreadLocal<int[]> TOLD = ThreadLocal.withInitial(() -> new int[1]);

    /** A version has a listener from now on; {@code teller} is the same object each time. */
    public static synchronized void listen(Teller teller) {
        for (Teller known : tellers) if (known == teller) return;
        Teller[] more = java.util.Arrays.copyOf(tellers, tellers.length + 1);
        more[tellers.length] = teller;
        tellers = more;
    }

    /** The level tells the clients, or its renderer, of a changed block. */
    public static void changed(Level level, BlockPos pos, BlockState before, BlockState after, int flags) {
        Teller[] now = tellers;
        if (now.length == 0 || TOLD.get()[0] > 0 || !onItsThread(level)) return;
        for (Teller teller : now) teller.changed(level, pos, before, after, flags);
    }

    /** Runs a level's notice whose listeners the caller has told itself. */
    public static void told(Runnable notice) {
        int[] depth = TOLD.get();
        depth[0]++;
        try {
            notice.run();
        } finally {
            depth[0]--;
        }
    }

    /** Listeners live on their level's thread; chunk meshing and generation workers mark blocks too. */
    private static boolean onItsThread(Level level) {
        if (level instanceof ServerLevel server) return server.getServer().isSameThread();
        return level.isClientSide() && net.minecraft.client.Minecraft.getInstance().isSameThread();
    }
}
