package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings;
import legacyconnector.v1_7_10.net.minecraft.client.settings.KeyBinding;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** GameSettings.keyBindings of 1.7.10, which screens for keys list: it was empty. */
class KeyList1710Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    private static List<String> names(GameSettings settings) {
        return Arrays.stream(GameSettings.mcc$get$keyBindings(settings)).map(KeyBinding::getKeyDescription).toList();
    }

    @Test
    void theGamesKeysInItsOrderThenTheMods() {
        GameSettings settings = new GameSettings();
        List<String> names = names(settings);
        assertEquals(List.of("key.attack", "key.use", "key.forward", "key.left", "key.back", "key.right", "key.jump", "key.sneak", "key.drop", "key.inventory",
                "key.chat", "key.playerlist", "key.pickItem", "key.command", "key.screenshot", "key.togglePerspective", "key.smoothCamera", "key.sprint",
                "key.fullscreen"), names.subList(0, 19));
        assertEquals("key.hotbar.1", names.get(19));
        assertEquals("key.hotbar.9", names.get(27));
        KeyBinding own = new KeyBinding("key.test.own", 38, "key.categories.misc");
        KeyBinding[] more = Arrays.copyOf(GameSettings.mcc$get$keyBindings(settings), names.size() + 1);
        more[names.size()] = own;
        GameSettings.mcc$set$keyBindings(settings, more);
        List<KeyBinding> after = Arrays.asList(GameSettings.mcc$get$keyBindings(settings));
        assertEquals(names.size() + 1, after.size(), "only the new one is registered");
        assertTrue(after.get(after.size() - 1) == own);
    }

    @Test
    void keysAreSortedAsThePlayerReadsThem() {
        KeyBinding pick = new KeyBinding("key.pickItem", -98, "key.categories.gameplay"), list = new KeyBinding("key.playerlist", 15, "key.categories.gameplay");
        assertTrue(list.compareTo(pick) < 0, "List Players comes before Pick Block");
    }
}
