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

    /** The versions whose listeners were told already of the notices this thread is in; null stands for all of them. */
    private static final ThreadLocal<java.util.ArrayList<Teller>> TOLD = ThreadLocal.withInitial(java.util.ArrayList::new);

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
        if (now.length == 0 || !onItsThread(level)) return;
        var told = TOLD.get();
        if (told.contains(null)) return;
        for (Teller teller : now) if (!told.contains(teller)) teller.changed(level, pos, before, after, flags);
    }

    /** Runs a level's notice; {@code by}: the version whose listeners the caller has told itself, null when no listener is to hear of it. */
    public static void told(Teller by, Runnable notice) {
        var told = TOLD.get();
        told.add(by);
        try {
            notice.run();
        } finally {
            told.remove(told.size() - 1);
        }
    }

    /** Listeners live on their level's thread; chunk meshing and generation workers mark blocks too. */
    private static boolean onItsThread(Level level) {
        if (level instanceof ServerLevel server) return server.getServer().isSameThread();
        return level.isClientSide() && net.minecraft.client.Minecraft.getInstance().isSameThread();
    }
}
