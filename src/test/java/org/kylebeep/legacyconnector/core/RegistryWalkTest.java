package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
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
