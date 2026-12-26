package org.kylebeep.legacyconnector.v1_20_1.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.slf4j.LoggerFactory;

/**
 * The screen event of a closing screen for mods of 1.18.2 and older. Forge posted {@code GuiOpenEvent} (1.18: {@code ScreenOpenEvent}) with no
 * screen when a screen was closed in a world, and a handler could keep the old screen or open another. 1.19 and NeoForge post it only when a screen
 * opens, and hosted mods of those versions expect exactly that, so this one call goes to the old mods' listeners alone.
 */
public final class ScreenCloses1201 {
    private record Listener(EventPriority priority, boolean receiveCanceled, Consumer<ScreenEvent.Opening> call, Object owner) {
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static boolean asking;

    private ScreenCloses1201() {
    }

    /** Whether a mod of this source version got the event of a closing screen (empty: not an older in-place mod). */
    public static boolean told(String sourceVersion) {
        String[] parts = sourceVersion.split("[^0-9]+");
        return parts.length > 1 && parts[0].equals("1") && !parts[1].isEmpty() && Integer.parseInt(parts[1]) >= 13 && Integer.parseInt(parts[1]) <= 18;
    }

    public static void add(EventPriority priority, boolean receiveCanceled, Consumer<ScreenEvent.Opening> call, Object owner) {
        LISTENERS.add(new Listener(priority, receiveCanceled, call, owner));
    }

    public static void remove(Object owner) {
        LISTENERS.removeIf(l -> l.owner == owner);
    }

    /** {@code setScreen(null)} with {@code old} open: true when a listener kept it or opened another instead. */
    public static boolean closing(Minecraft mc, Screen old) {
        if (LISTENERS.isEmpty() || asking || mc.level == null || mc.player == null || mc.player.isDeadOrDying()) return false;
        ScreenEvent.Opening event = new ScreenEvent.Opening(old, old);
        event.setNewScreen(null);
        List<Listener> order = new ArrayList<>(LISTENERS);
        order.sort(Comparator.comparingInt(l -> l.priority.ordinal()));
        asking = true;
        try {
            for (Listener l : order) {
                if (event.isCanceled() && !l.receiveCanceled) continue;
                try {
                    l.call.accept(event);
                } catch (RuntimeException | LinkageError e) {
                    LoggerFactory.getLogger("LegacyConnector/ScreenEvents").error("A screen listener failed on the closing of {}", old.getClass().getName(), e);
                }
            }
        } finally {
            asking = false;
        }
        if (event.isCanceled()) return true;
        if (event.getNewScreen() == null) return false;
        mc.setScreen(event.getNewScreen());
        return true;
    }
}
