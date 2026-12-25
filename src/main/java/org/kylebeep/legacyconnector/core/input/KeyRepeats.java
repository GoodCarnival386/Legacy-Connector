package org.kylebeep.legacyconnector.core.input;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * The presses of a key binding as a legacy mod counts them ({@code KeyBinding.isPressed}, the field {@code pressTime}). LWJGL 2 reported a held key once while
 * playing (repeats were for text fields); the modern game gets a repeat about thirty times a second and counts each as a click, so a player who had walked with W
 * held left hundreds of presses for the first mod that asked, and a held key toggled a mod's mode on and off. The clicks that came from repeats are counted here and
 * left out of what the legacy side sees; the game's own count stays as it is. Client, render thread.
 */
public final class KeyRepeats {
    /** Per mapping: how many of its waiting clicks are repeats. */
    private static final Map<KeyMapping, Integer> REPEATED = new WeakHashMap<>();
    private static Field clickCount;
    private static boolean installed;

    private KeyRepeats() {}

    /** Listens for the key events (once, whichever version's mods ask first): before every mod, after the game counted the click. */
    public static synchronized void install() {
        if (installed) return;
        installed = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, KeyRepeats::onKey);
    }

    private static void onKey(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_RELEASE || Minecraft.getInstance().options == null) return;
        var key = com.mojang.blaze3d.platform.InputConstants.getKey(event.getKey(), event.getScanCode());
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (!mapping.isActiveAndMatches(key)) continue;
            int now = after(REPEATED.getOrDefault(mapping, 0), waiting(mapping), event.getAction() == GLFW.GLFW_REPEAT);
            if (now == 0) REPEATED.remove(mapping);
            else REPEATED.put(mapping, now);
        }
    }

    /** The repeats among {@code waiting} clicks once one more came in; clicks the game took since then took the repeats with them. */
    static int after(int repeated, int waiting, boolean repeat) {
        if (waiting <= 0) return 0;
        int before = Math.min(repeated, waiting - 1);
        return repeat ? before + 1 : before;
    }

    /** How many real presses wait. */
    public static int presses(KeyMapping mapping) {
        int waiting = waiting(mapping);
        return waiting - Math.min(REPEATED.getOrDefault(mapping, 0), waiting);
    }

    /** Takes one real press, as {@code KeyBinding.isPressed} did. */
    public static boolean consume(KeyMapping mapping) {
        return presses(mapping) > 0 && mapping.consumeClick();
    }

    /** Sets the waiting presses (the legacy field was writable). */
    public static void set(KeyMapping mapping, int presses) {
        try {
            field().setInt(mapping, Math.max(0, presses));
            REPEATED.remove(mapping);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the count stays
        }
    }

    private static int waiting(KeyMapping mapping) {
        try {
            return field().getInt(mapping);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    private static synchronized Field field() throws ReflectiveOperationException {
        if (clickCount == null) {
            Field f = KeyMapping.class.getDeclaredField("clickCount");
            f.setAccessible(true);
            clickCount = f;
        }
        return clickCount;
    }
}
