package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Up to 1.18.2 the game's packet of a click left before the item was used or the block broken: an old mod's packets follow it. */
class AfterClickTest {
    private final List<String> sent = new ArrayList<>();

    private void mod(String packet) {
        if (!AfterClick.later(() -> sent.add(packet))) sent.add(packet);
    }

    /** The end of the game's {@code startPrediction}. */
    private void game(String packet) {
        if (!AfterClick.takeUnsent()) sent.add(packet);
    }

    @Test
    void placedBlockSendsAfterTheClick() {
        AfterClick.click(false, () -> {
            mod("use first");
            mod("activated");
            AfterClick.after(() -> { mod("placed 1"); mod("placed 2"); return null; });
            game("use on");
        });
        assertEquals(List.of("use first", "activated", "use on", "placed 1", "placed 2"), sent);
    }

    @Test
    void breakingAndUsingInTheAir() {
        AfterClick.click(true, () -> {
            AfterClick.before(() -> { mod("1.7.10 event"); return null; });
            mod("item");
            game("dig");
        });
        assertEquals(List.of("1.7.10 event", "dig", "item"), sent);
    }

    @Test
    void aClickWithinAClickWaitsForTheOuterOne() {
        AfterClick.click(true, () -> {
            mod("a");
            AfterClick.click(false, () -> { mod("b"); game("inner"); });
            game("outer");
        });
        assertEquals(List.of("inner", "outer", "a", "b"), sent);
    }

    @Test
    void nothingIsLostOrKeptWhenAClickFails() {
        assertThrows(IllegalStateException.class, () -> AfterClick.click(true, () -> { mod("a"); throw new IllegalStateException(); }));
        assertEquals(List.of("a"), sent);
        mod("next");
        assertEquals(List.of("a", "next"), sent);
    }

    @Test
    void useFirstOfTheOldestVersionsKeepsThePacket() {
        AfterClick.click(false, () -> { mod("own"); AfterClick.unsent(); game("use on"); });
        AfterClick.click(false, () -> game("next click"));
        AfterClick.unsent(); // no click: nothing to keep back later
        AfterClick.click(false, () -> game("third"));
        assertEquals(List.of("own", "next click", "third"), sent);
    }

    @Test
    void otherThreadsDoNotWait() throws InterruptedException {
        AfterClick.click(true, () -> {
            Thread server = new Thread(() -> mod("server"));
            server.start();
            try {
                server.join();
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
            game("dig");
        });
        assertEquals(List.of("server", "dig"), sent);
    }

    @Test
    void versionsWithTheOldOrder() {
        for (String v : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2"}) assertTrue(AfterClick.packetFirst(v), v);
        for (String v : new String[] {"1.19.2", "1.20.1", "", null}) assertFalse(AfterClick.packetFirst(v), String.valueOf(v));
    }
}
