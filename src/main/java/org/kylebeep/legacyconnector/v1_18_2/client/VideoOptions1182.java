package org.kylebeep.legacyconnector.v1_18_2.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.OptionsList;
import org.kylebeep.legacyconnector.v1_16_5.client.Option1165;

/**
 * 1.18.2's {@code VideoSettingsScreen.OPTIONS}: the options the screen lists two in a row, in that order (read in 1.18.2's class; 1.21.1 lists the same
 * twenty in the same order and three more). A mod replaces an entry to show another control for the setting (a slider for the GUI scale, whose control is
 * a cycle button in both versions). 1.21.1 makes its list at each opening: an entry a mod replaced takes the place of 1.21.1's option there, the others
 * stay 1.21.1's own.
 *
 * <p>Other mods hook the call the screen handed that list to (a borderless full screen mode in the place of the full screen switch): the layer makes the old
 * call again before the list is filled, and the screen shows what the mods made of it.
 */
public final class VideoOptions1182 {
    private VideoOptions1182() {}

    private static final List<Function<Options, OptionInstance<?>>> OWN = List.of(Options::graphicsMode, Options::renderDistance, Options::prioritizeChunkUpdates,
            Options::simulationDistance, Options::ambientOcclusion, Options::framerateLimit, Options::enableVsync, Options::bobView, Options::guiScale,
            Options::attackIndicator, Options::gamma, Options::cloudStatus, Options::fullscreen, Options::particles, Options::mipmapLevels, Options::entityShadows,
            Options::screenEffectScale, Options::entityDistanceScaling, Options::fovEffectScale, Options::showAutosaveIndicator);

    /** An entry without a constant of {@link Option1165}: 1.21.1's control. */
    private static final class Own extends Option1165 {
        private final Function<Options, OptionInstance<?>> option;

        Own(String key, Function<Options, OptionInstance<?>> option) {
            super(key);
            this.option = option;
        }

        @Override
        public AbstractWidget createButton(Options options, int x, int y, int width) {
            return option.apply(options).createButton(options, x, y, width);
        }
    }

    private static final String[] KEYS = {"options.graphics", "options.renderDistance", "options.prioritizeChunkUpdates", "options.simulationDistance", "options.ao",
        "options.framerateLimit", "options.vsync", "options.viewBobbing", "options.guiScale", "options.attackIndicator", "options.gamma", "options.renderClouds",
        "options.fullscreen", "options.particles", "options.mipmapLevels", "options.entityShadows", "options.screenEffectScale", "options.entityDistanceScaling",
        "options.fovEffectScale", "options.autosaveIndicator"};

    private static final Option1165[] FIRST = new Option1165[KEYS.length];
    /** The array mods write to. */
    private static final Option1165[] OPTIONS;

    static {
        for (int i = 0; i < FIRST.length; i++) FIRST[i] = new Own(KEYS[i], OWN.get(i));
        FIRST[4] = Option1165.AMBIENT_OCCLUSION;
        FIRST[5] = Option1165.FRAMERATE_LIMIT;
        FIRST[8] = Option1165.GUI_SCALE;
        FIRST[9] = Option1165.ATTACK_INDICATOR;
        FIRST[12] = Option1165.USE_FULLSCREEN;
        OPTIONS = FIRST.clone();
    }

    public static Option1165[] options() {
        return OPTIONS;
    }

    /** The lists the old call was made with while the screen is being filled; null outside of it. */
    private static List<Option1165> asked;

    /**
     * The screen's {@code list.addSmall(options)}. {@code hooks} makes the old calls the mods hook ({@link #ask}, {@link #ask1182}), which give the list as
     * the mods want it; {@code own} is 1.21.1's own call for the entries that stayed, {@code row} adds a row of two controls.
     */
    public static void addSmall(Options options, OptionInstance<?>[] all, Consumer<Option1165[]> hooks, Consumer<OptionInstance<?>[]> own,
            BiConsumer<AbstractWidget, AbstractWidget> row) {
        List<Option1165> wanted = new ArrayList<>();
        asked = wanted;
        try {
            hooks.accept(OPTIONS.clone());
        } finally {
            asked = null;
        }
        if (wanted.equals(Arrays.asList(FIRST))) {
            own.accept(all);
            return;
        }
        List<Object> shown = new ArrayList<>();
        List<OptionInstance<?>> rest = new ArrayList<>(Arrays.asList(all));
        for (Function<Options, OptionInstance<?>> o : OWN) rest.remove(o.apply(options));
        for (Option1165 o : wanted) {
            if (o == null) continue;
            int i = Arrays.asList(FIRST).indexOf(o);
            shown.add(i < 0 ? o : OWN.get(i).apply(options));
        }
        // what 1.21.1 lists and 1.18.2 did not have
        shown.addAll(rest);
        for (int i = 0; i < shown.size(); i += 2) {
            Object left = shown.get(i), right = i + 1 < shown.size() ? shown.get(i + 1) : null;
            if (left instanceof OptionInstance<?> l && (right == null || right instanceof OptionInstance<?>)) {
                own.accept(right == null ? new OptionInstance<?>[] {l} : new OptionInstance<?>[] {l, (OptionInstance<?>) right});
            } else {
                row.accept(control(options, left), right == null ? null : control(options, right));
            }
        }
    }

    /**
     * The old call {@code OptionsList.addSmall(Option[])} as a mod of 1.16.5 or older hooks it: a static call with the same operands. What reaches it is what
     * the mod leaves of the list, and the mods of 1.17 and 1.18 are asked with that.
     */
    public static void ask(OptionsList list, Option1165[] options) {
        if (asked != null) asked.addAll(Arrays.asList(options));
    }

    /** {@link #ask} for the mods of 1.17 to 1.18.2, whose full screen constant is a {@code CycleOption}. */
    public static void ask1182(OptionsList list, Option1165[] options) {
        if (asked != null) asked.addAll(Arrays.asList(swapped(options, CycleOptions1182.useFullscreen(), Option1165.USE_FULLSCREEN)));
    }

    /** What the call for 1.16.5's mods gave, as the list the call for 1.17's and 1.18's mods starts from. */
    public static Option1165[] answered() {
        Option1165[] given = asked.toArray(new Option1165[0]);
        asked.clear();
        return swapped(given, Option1165.USE_FULLSCREEN, CycleOptions1182.useFullscreen());
    }

    private static Option1165[] swapped(Option1165[] options, Option1165 from, Option1165 to) {
        Option1165[] out = options.clone();
        for (int i = 0; i < out.length; i++) if (out[i] == from) out[i] = to;
        return out;
    }

    private static AbstractWidget control(Options options, Object entry) {
        return entry instanceof OptionInstance<?> own ? own.createButton(options) : ((Option1165) entry).createButton(options, 0, 0, 150);
    }

    /** The GUI scale was written and the window not told yet. */
    private static boolean unapplied;

    /**
     * 1.18.2's {@code options.guiScale = scale}: a field, the screen that changed it resized the display afterwards ({@code VideoSettingsScreen}'s mouse
     * methods, or the mod itself). 1.21.1's option resizes it at once, which would rebuild the screen under a slider that is being dragged.
     */
    public static void writeGuiScale(Options options, int scale) {
        OptionInstance<Integer> option = options.guiScale();
        if (option.get() == scale) return;
        option.value = scale;
        unapplied = true;
    }

    /** Whether the scale was written since the last question and differs from {@code before}. */
    public static boolean guiScaleToApply(Options options, int before) {
        boolean written = unapplied;
        unapplied = false;
        return written && options.guiScale().get() != before;
    }
}
