package org.kylebeep.legacyconnector.core.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class OptionKeyNamesTest {
    /** A key, by identity as the game's. */
    private static final class Key {
        final String name;
        final boolean hosted;

        Key(String name, boolean hosted) {
            this.name = name;
            this.hosted = hosted;
        }
    }

    private static Map<Key, String> names(Key... keys) {
        return OptionKeyNames.names(List.of(keys), k -> k.name, k -> k.hosted, (name, key) -> false);
    }

    /** What FML's early window does with the lines at the next start: throws at a second line of one name. */
    private static Map<String, Key> readAtStart(Map<Key, String> renamed, Key... keys) {
        return List.of(keys).stream().collect(Collectors.toMap(k -> "key_" + renamed.getOrDefault(k, k.name), k -> k));
    }

    @Test
    void differentNamesStay() {
        assertTrue(names(new Key("key.jump", false), new Key("key.a", true), new Key("key.b", true)).isEmpty());
    }

    @Test
    void theNativeModKeepsItsNameWhoeverRegistersFirst() {
        Key old = new Key("key.carbon_config.key", true), now = new Key("key.carbon_config.key", false);
        assertEquals(Map.of(old, "key.carbon_config.key.2"), Map.copyOf(names(old, now)));
        assertEquals(Map.of(old, "key.carbon_config.key.2"), Map.copyOf(names(now, old)));
        assertEquals(2, readAtStart(names(old, now), old, now).size());
    }

    @Test
    void twoHostedModsOfOneNameAndANumberedNameThatExists() {
        Key a = new Key("key.x", true), b = new Key("key.x", true), c = new Key("key.x", true), numbered = new Key("key.x.2", true);
        Map<Key, String> out = names(a, b, numbered, c);
        assertEquals(Map.of(b, "key.x.3", c, "key.x.4"), Map.copyOf(out));
        assertEquals(4, readAtStart(out, a, b, numbered, c).size());
    }

    @Test
    void aNameTheGamesTableHoldsForAnotherKeyIsLeftAlone() {
        Key a = new Key("key.x", false), b = new Key("key.x", true);
        assertEquals("key.x.3", OptionKeyNames.names(List.of(a, b), k -> k.name, k -> k.hosted, (name, key) -> name.equals("key.x.2")).get(b));
    }

    @Test
    void aKeyListedTwiceIsWrittenOnce() {
        Key a = new Key("key.x", true), b = new Key("key.y", true);
        assertEquals(List.of(a, b), OptionKeyNames.once(List.of(a, b, a)));
    }
}
