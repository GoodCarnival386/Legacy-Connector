package org.kylebeep.legacyconnector.core;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Which legacy commands each player may use. The old games asked every command at each Tab ({@code CommandHandler.getPossibleCommands}), so a command
 * whose answer depends on something else (a debug mode another command switches on, the world the player stands in) came and went by itself. The
 * present game sends the list once: it is sent again when an answer changed.
 */
public final class CommandAnswers {
    private static final List<Function<ServerPlayer, Set<String>>> USABLE = new CopyOnWriteArrayList<>();
    private static final CommandAnswers SENT = new CommandAnswers();
    private static boolean listening;

    private final Map<UUID, Set<String>> last = new ConcurrentHashMap<>();

    CommandAnswers() {}

    /** Adds a source of legacy commands: the names of those the player may use now. */
    public static synchronized void add(Function<ServerPlayer, Set<String>> usable) {
        USABLE.add(usable);
        if (listening) return;
        listening = true;
        // the list went out while the player joined
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) SENT.changed(p.getUUID(), usable(p));
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) recheck(p);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> SENT.last.remove(e.getEntity().getUUID()));
    }

    /** After a legacy command ran: whoever may use other commands than before gets the list again. */
    public static void recheck(MinecraftServer server) {
        if (server == null || !server.isSameThread()) return;
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) recheck(p);
    }

    private static void recheck(ServerPlayer player) {
        if (SENT.changed(player.getUUID(), usable(player))) player.server.getCommands().sendCommands(player);
    }

    private static Set<String> usable(ServerPlayer player) {
        Set<String> out = new HashSet<>();
        for (var source : USABLE) out.addAll(source.apply(player));
        return out;
    }

    /** Notes the answers of a player; whether there were others before. */
    boolean changed(UUID player, Set<String> now) {
        Set<String> before = last.put(player, Set.copyOf(now));
        return before != null && !before.equals(now);
    }
}
