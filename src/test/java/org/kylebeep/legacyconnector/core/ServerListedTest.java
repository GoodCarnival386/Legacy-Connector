package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The client's own list of listed players: the server adds, takes out and pings; a mod's changes stay. */
class ServerListedTest {
    private static final class Info {
        final String name;
        int ping;

        Info(String name) {
            this.name = name;
        }
    }

    private final ServerListed<Info> listed = new ServerListed<>(i -> i.name, Info::new, (i, ping) -> i.ping = ping);
    private final Map<String, Integer> server = new LinkedHashMap<>(Map.of("ann", 10));

    private List<String> names(List<Info> list) {
        return list.stream().map(i -> i.name).toList();
    }

    @Test
    void anEntryAModReplacedStaysAndKeepsItsPing() {
        var list = listed.update(server);
        var mine = new Info("ann");
        list.set(0, mine);
        server.put("ann", 50);
        assertEquals(List.of(mine), listed.update(server));
        assertEquals(50, mine.ping);
    }

    @Test
    void joinsAndLeavesArriveAndAModsOwnEntryStays() {
        var first = listed.update(server);
        first.add(new Info("made up"));
        server.put("bob", 20);
        var second = listed.update(server);
        assertNotSame(first, second);
        assertEquals(List.of("ann", "made up", "bob"), names(second));
        server.remove("ann");
        assertEquals(List.of("made up", "bob"), names(listed.update(server)));
    }

    @Test
    void whatAModTookOutIsNotPutBack() {
        listed.update(server).clear();
        assertEquals(List.of(), listed.update(server));
    }
}
