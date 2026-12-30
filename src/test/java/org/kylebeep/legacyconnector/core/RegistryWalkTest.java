package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import oldmod.WalkingHelpers;
import org.junit.jupiter.api.Test;

/** An item that lists every block for its subtypes (facades) is not asked while the mods load, and does not keep a list it began then. */
class RegistryWalkTest {
    static class Facades {
        static int asked;
        List<String> kept;

        List<String> list(boolean catches) {
            if (kept == null) {
                kept = new ArrayList<>();
                asked++;
                try {
                    RegistryWalk.starts(); // the iterator of the registry
                    kept.add("stone");
                } catch (RuntimeException e) {
                    if (!catches) throw e;
                }
            }
            return kept;
        }
    }

    @Test
    void aWalkEndsTheQuestionAndTheItemForgetsTheListItBegan() {
        for (boolean catches : new boolean[] {false, true}) {
            Facades.asked = 0;
            Facades item = new Facades();
            assertTrue(RegistryWalk.asks(item, () -> item.list(catches)));
            assertNull(item.kept, "the list it began");
            assertEquals(0, Facades.asked, "a static field too");
            assertEquals(List.of("stone"), item.list(catches), "asked again once the mods have loaded");
        }
    }

    @Test
    void aClassThatFillsItsTableWhenItIsFirstUsedIsNotBroken() {
        assertTrue(RegistryWalk.asks(new Facades(), () -> WalkingHelpers.Table.ALL.size()), "the item is still asked again");
        assertEquals(List.of("stone"), WalkingHelpers.Table.ALL);
    }

    @Test
    void aHelperThatKeepsTheListFillsIt() {
        WalkingHelpers.Keeper helper = new WalkingHelpers.Keeper();
        assertTrue(RegistryWalk.asks(new Facades(), helper::list), "the item is still asked again");
        assertEquals(List.of("stone"), helper.list());
    }

    /** An item that fills collections it made before, and notes in a flag that it did. */
    static class Filled {
        final List<String> all = new ArrayList<>(List.of("own"));
        final java.util.Map<String, Integer> numbers = new java.util.HashMap<>();
        boolean done;

        List<String> list() {
            if (!done) {
                done = true;
                all.add("early");
                numbers.put("early", 1);
                RegistryWalk.starts();
                all.add("stone");
            }
            return all;
        }
    }

    @Test
    void aListThatWasThereBeforeHoldsWhatItHeld() {
        Filled item = new Filled();
        assertTrue(RegistryWalk.asks(item, item::list));
        assertEquals(List.of("own"), item.all);
        assertTrue(item.numbers.isEmpty());
        assertEquals(List.of("own", "early", "stone"), item.list(), "nothing twice");
    }

    @Test
    void anItemThatWalksNothingKeepsWhatItMade() {
        Facades item = new Facades();
        assertFalse(RegistryWalk.asks(item, () -> item.kept = List.of("own")));
        assertEquals(List.of("own"), item.kept);
    }

    @Test
    void anotherFailureStaysOne() {
        assertThrows(IllegalStateException.class, () -> RegistryWalk.asks(new Facades(), () -> {
            throw new IllegalStateException();
        }));
        RegistryWalk.starts(); // nobody is asked any more
    }
}
