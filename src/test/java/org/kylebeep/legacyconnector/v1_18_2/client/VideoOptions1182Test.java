package org.kylebeep.legacyconnector.v1_18_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_16_5.client.Option1165;

/** What the video settings show after mods hooked the old call that hands over the list of options. */
class VideoOptions1182Test {
    private static final int FULLSCREEN = 12;

    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    /** A control of a mod; its widget is not looked at. */
    private static final class Mods extends Option1165 {
        private int made;

        Mods() {
            super("options.fullscreen");
        }

        @Override
        public AbstractWidget createButton(Options options, int x, int y, int width) {
            made++;
            return null;
        }
    }

    private static Options options() throws ReflectiveOperationException {
        Options o = (Options) Allocated.of(Options.class);
        for (Field f : Options.class.getDeclaredFields()) {
            if (f.getType() == OptionInstance.class) Allocated.set(o, Options.class, f.getName(), OptionInstance.createBoolean(f.getName(), true));
        }
        return o;
    }

    private static OptionInstance<?>[] today(Options o) {
        return new OptionInstance<?>[] {o.graphicsMode(), o.renderDistance(), o.prioritizeChunkUpdates(), o.simulationDistance(), o.ambientOcclusion(), o.framerateLimit(),
            o.enableVsync(), o.bobView(), o.guiScale(), o.attackIndicator(), o.gamma(), o.cloudStatus(), o.fullscreen(), o.particles(), o.mipmapLevels(), o.entityShadows(),
            o.screenEffectScale(), o.entityDistanceScaling(), o.fovEffectScale(), o.showAutosaveIndicator(), o.glintSpeed()};
    }

    /** Every option the screen got through its own call, in order; a row of controls is one null. */
    private static List<OptionInstance<?>> shown(Options o, UnaryOperator<Option1165[]> old, UnaryOperator<Option1165[]> newer) {
        List<OptionInstance<?>> out = new ArrayList<>();
        Consumer<Option1165[]> hooks = list -> {
            VideoOptions1182.ask(null, old.apply(list));
            VideoOptions1182.ask1182(null, newer.apply(VideoOptions1182.answered()));
        };
        VideoOptions1182.addSmall(o, today(o), hooks, some -> out.addAll(Arrays.asList(some)), (left, right) -> out.add(null));
        return out;
    }

    @Test
    void withoutAModsChangeTheScreenIsTodays() throws ReflectiveOperationException {
        Options o = options();
        assertEquals(Arrays.asList(today(o)), shown(o, l -> l, l -> l));
    }

    @Test
    void theFullScreenSwitchIsFoundByTheConstantOfEachVersion() throws ReflectiveOperationException {
        Options o = options();
        shown(o, l -> {
            assertSame(Option1165.USE_FULLSCREEN, l[FULLSCREEN]);
            return l;
        }, l -> {
            assertSame(CycleOptions1182.useFullscreen(), l[FULLSCREEN]);
            return l;
        });
    }

    @Test
    void aModsControlsTakeThePlaceOfTheOnesTheyReplace() throws ReflectiveOperationException {
        Options o = options();
        Mods mine = new Mods();
        UnaryOperator<Option1165[]> swap = l -> {
            Option1165[] out = l.clone();
            out[FULLSCREEN] = out[FULLSCREEN + 1] = mine;
            return out;
        };
        List<OptionInstance<?>> expected = new ArrayList<>(Arrays.asList(today(o)));
        expected.remove(FULLSCREEN);
        expected.set(FULLSCREEN, null);
        assertEquals(expected, shown(o, swap, l -> l));
        assertEquals(expected, shown(o, l -> l, swap));
        assertEquals(4, mine.made);
    }

    /** What only the current game lists follows the entries a mod kept. */
    @Test
    void anEntryLeftOutIsGoneAndTodaysOwnStay() throws ReflectiveOperationException {
        Options o = options();
        List<OptionInstance<?>> expected = new ArrayList<>(Arrays.asList(today(o)));
        expected.remove(0);
        assertEquals(expected, shown(o, l -> Arrays.copyOfRange(l, 1, l.length), l -> l));
    }
}
