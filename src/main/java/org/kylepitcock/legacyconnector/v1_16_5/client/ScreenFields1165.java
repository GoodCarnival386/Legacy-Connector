package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.google.common.collect.MapMaker;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.ClientGaps1192;

/**
 * Screen fields of 1.16.5 that later versions removed or turned into something else (forward stage A1: {@code $get$}/{@code $set$} rows of
 * {@code forward/1.16.5/mc-calls.tsv} and static rows of {@code mc-fields.tsv}, section "removed screen fields"). Each answers what the field held
 * in 1.16.5, read from the 1.21.1 screen. Render thread only.
 */
public final class ScreenFields1165 {
    private ScreenFields1165() {}

    // ------------------------------------------------------------------ Screen.passEvents

    private static final Map<Screen, Boolean> PASS_EVENTS = new MapMaker().weakKeys().makeMap();

    /**
     * {@code screen.passEvents}: 1.16 let the game see key presses while such a screen was open. 1.19.4 removed the field and the game no longer asks;
     * the value is kept per screen so the mod reads what it wrote (the game does not act on it: see docs/wiki/Legacy-1.16.5.md).
     */
    public static boolean passEvents(Screen screen) {
        Boolean v = screen == null ? null : PASS_EVENTS.get(screen);
        return v != null && v;
    }

    public static void setPassEvents(Screen screen, boolean value) {
        if (screen == null) return;
        if (value) PASS_EVENTS.put(screen, Boolean.TRUE);
        else PASS_EVENTS.remove(screen);
    }

    // ------------------------------------------------------------------ EffectRenderingInventoryScreen.doRenderEffects

    /**
     * {@code screen.doRenderEffects}: whether the screen draws the player's effects beside the inventory. 1.18 made it {@code canSeeEffects()} (room
     * beside the inventory) checked in {@code render} together with the player having effects: the same two conditions.
     */
    public static boolean doRenderEffects(EffectRenderingInventoryScreen<?> screen) {
        Minecraft mc = Minecraft.getInstance();
        return screen.canSeeEffects() && mc.player != null && !mc.player.getActiveEffects().isEmpty();
    }

    // ------------------------------------------------------------------ CreateWorldScreen.displayOptions

    private static volatile Field tabManager;

    /**
     * {@code screen.displayOptions}: whether the world options (type, seed, structures) were shown instead of the game options ("More World
     * Options..."). 1.19.4 put them on tabs: true while the world tab is the current one.
     */
    public static boolean displayOptions(CreateWorldScreen screen) {
        try {
            Field f = tabManager;
            if (f == null) {
                f = CreateWorldScreen.class.getDeclaredField("tabManager");
                f.setAccessible(true);
                tabManager = f;
            }
            Tab tab = ((TabManager) f.get(screen)).getCurrentTab();
            return tab != null && tab.getClass().getName().endsWith("$WorldTab");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ CreativeModeInventoryScreen.selectedTab (static)

    /** {@code CreativeModeInventoryScreen.selectedTab}: the index of the selected tab (1.19.3 keeps the tab itself), as the legacy tab list numbers it. */
    public static int selectedTab() {
        return ClientGaps1192.getSelectedTab(null);
    }

    // ------------------------------------------------------------------ AccessibilityOptionsScreen.OPTIONS (static)

    /**
     * {@code AccessibilityOptionsScreen.OPTIONS}: the screen's options as 1.16 {@code AbstractOption}s (a mod lays them out again, often with its own
     * added). 1.19 made them {@code OptionInstance}s, listed by the screen's private {@code options(Options)}; each is wrapped, followed by the options
     * legacy mods added through {@link #setAccessibilityOptions}.
     */
    public static Option1165[] accessibilityOptions() {
        OptionInstance<?>[] instances;
        try {
            Method m = AccessibilityOptionsScreen.class.getDeclaredMethod("options", Options.class);
            m.setAccessible(true);
            instances = (OptionInstance<?>[]) m.invoke(null, Minecraft.getInstance().options);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return new Option1165[0];
        }
        List<Option1165> extras = accessibilityExtras;
        Option1165[] out = new Option1165[instances.length + extras.size()];
        for (int i = 0; i < instances.length; i++) out[i] = new Instance(instances[i]);
        for (int i = 0; i < extras.size(); i++) out[instances.length + i] = extras.get(i);
        return out;
    }

    private static volatile List<Option1165> accessibilityExtras = List.of();

    /**
     * {@code AccessibilityOptionsScreen.OPTIONS = array}: a mod writes the screen's options back with its own added. The game's own entries (the wrapped
     * instances) stay the screen's; the others are kept and drawn after them ({@code AccessibilityOptions1165Mixin}, {@link #accessibilityExtraWidgets}).
     */
    public static void setAccessibilityOptions(Option1165[] options) {
        List<Option1165> extras = new ArrayList<>();
        if (options != null) {
            for (Option1165 option : options) {
                if (option != null && !(option instanceof Instance)) extras.add(option);
            }
        }
        accessibilityExtras = List.copyOf(extras);
    }

    /** The widgets of the options legacy mods added to the accessibility screen (empty when none did). */
    public static List<AbstractWidget> accessibilityExtraWidgets(Options options) {
        List<Option1165> extras = accessibilityExtras;
        if (extras.isEmpty()) return List.of();
        List<AbstractWidget> widgets = new ArrayList<>(extras.size());
        for (Option1165 option : extras) widgets.add(option.createButton(options, 0, 0, 150));
        return widgets;
    }

    /** A 1.21.1 option as a 1.16 one: its widget is the option's own. */
    static final class Instance extends Option1165 {
        final OptionInstance<?> option;

        Instance(OptionInstance<?> option) {
            super(option.toString()); // the caption's text: a key without a translation shows as itself
            this.option = option;
        }

        @Override
        public AbstractWidget createButton(Options options, int x, int y, int width) {
            return option.createButton(options, x, y, width);
        }
    }
}
