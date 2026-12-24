package org.kylebeep.legacyconnector.core;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;

/**
 * What legacy mods make of a player's line of chat. Up to 1.12.2 Forge's {@code ServerChatEvent} held the whole line, name included
 * ({@code chat.type.text} of the player and the words), and whatever a mod left there went to everyone. The modern event holds the words only and
 * the game puts the name in front. So new words go into the event; another line is sent as it is once all mods had the event, and the game's own is
 * dropped. That line carries no signature: it is not what the player wrote.
 */
public final class ChatLines {
    private ChatLines() {}

    private static final String KEY = "chat.type.text";
    private static final Map<ServerChatEvent, Component> LINES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicBoolean LISTENING = new AtomicBoolean();

    /** Called where a legacy version starts to listen to chat. */
    public static void listen() {
        if (LISTENING.compareAndSet(false, true)) NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ChatLines::send);
    }

    /** The line a mod of another legacy version put in place of the game's, null when none did. */
    public static Component line(ServerChatEvent event) {
        return LINES.get(event);
    }

    /** What the mods of one version left of the line they were given; null: nothing is to be sent. */
    public static void answer(ServerChatEvent event, Component given, Component left) {
        if (left == null) {
            event.setCanceled(true);
        } else if (!left.equals(given)) {
            Component words = LINES.containsKey(event) ? null : words(given, left);
            if (words != null) event.setMessage(words);
            else LINES.put(event, left);
        }
    }

    /** The words of a line that differs from the one given in nothing else, null when it does. */
    static Component words(Component given, Component left) {
        if (!(given.getContents() instanceof TranslatableContents a) || !(left.getContents() instanceof TranslatableContents b)) return null;
        if (!KEY.equals(a.getKey()) || !KEY.equals(b.getKey()) || a.getArgs().length != 2 || b.getArgs().length != 2) return null;
        if (!left.getSiblings().isEmpty() || !left.getStyle().equals(given.getStyle()) || !a.getArgs()[0].equals(b.getArgs()[0])) return null;
        return b.getArgs()[1] instanceof Component c ? c : Component.literal(String.valueOf(b.getArgs()[1])).withStyle(Style.EMPTY);
    }

    private static void send(ServerChatEvent event) {
        Component line = LINES.remove(event);
        if (line == null || event.isCanceled()) return;
        event.setCanceled(true);
        ServerPlayer player = event.getPlayer();
        // the old packet was one of chat: a player who hid chat got none
        player.server.getPlayerList().broadcastSystemMessage(line, p -> p.getChatVisibility() == ChatVisiblity.FULL ? line : null, false);
        if (player.connection != null) player.connection.detectRateSpam();
    }
}
