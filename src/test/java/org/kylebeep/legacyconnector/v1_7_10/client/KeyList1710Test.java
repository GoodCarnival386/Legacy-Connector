package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings;
import legacyconnector.v1_7_10.net.minecraft.client.settings.KeyBinding;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** GameSettings.keyBindings, which screens for keys list: of 1.7.10 (it was empty) and of 1.12.2 (it was made anew at every read). */
class KeyList1710Test {
    @TempDir
    static Path gameDir;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        // 1.12.2 options name their file in the game folder
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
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

    /** A plain field in the original: read in loops twice a step, compared, and written into. */
    @Test
    void oneArrayUntilAKeyIsRegisteredOrAModSetsIt1710() {
        var settings = new GameSettings();
        var keys = GameSettings.mcc$get$keyBindings(settings);
        assertSame(settings.keyBindAttack, keys[0]);
        assertSame(keys, GameSettings.mcc$get$keyBindings(settings));
        settings.keyBindAttack = new KeyBinding("key.test.attack", 30, "key.categories.misc");
        assertSame(keys, GameSettings.mcc$get$keyBindings(settings), "writing a key's field leaves the array alone");
        var written = new KeyBinding("key.test.written", 31, "key.categories.misc");
        keys[1] = written;
        var registered = new KeyBinding("key.test.registered", 32, "key.categories.misc");
        KeyBinding.mcc$register(registered);
        var longer = GameSettings.mcc$get$keyBindings(settings);
        assertEquals(keys.length + 1, longer.length);
        assertSame(registered, longer[keys.length]);
        assertSame(written, longer[1], "what a mod wrote into the array stays");
        KeyBinding[] own = {registered, longer[0], new KeyBinding("key.test.set", 33, "key.categories.misc")};
        GameSettings.mcc$set$keyBindings(settings, own);
        assertSame(own, GameSettings.mcc$get$keyBindings(settings), "a mod's array is kept in its order");
        assertTrue(KeyBinding.mcc$registered().contains(own[2]));
    }

    /** A plain field in the original: read in loops twice a step, compared, and written into. */
    @Test
    void oneArrayUntilAKeyIsRegisteredOrAModSetsIt1122() {
        var settings = new legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings();
        var keys = legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$keyBindings(settings);
        assertSame(settings.keyBindAttack, keys[0]);
        assertSame(keys, legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$keyBindings(settings));
        settings.keyBindAttack = new legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding("key.test.attack", 30, "key.categories.misc");
        assertSame(keys, legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$keyBindings(settings), "writing a key's field leaves the array alone");
        var written = new legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding("key.test.written", 31, "key.categories.misc");
        keys[1] = written;
        var registered = new legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding("key.test.registered", 32, "key.categories.misc");
        legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding.mcc$register(registered);
        var longer = legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$keyBindings(settings);
        assertEquals(keys.length + 1, longer.length);
        assertSame(registered, longer[keys.length]);
        assertSame(written, longer[1], "what a mod wrote into the array stays");
        legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding[] own = {registered, longer[0], new legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding("key.test.set", 33, "key.categories.misc")};
        legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$set$keyBindings(settings, own);
        assertSame(own, legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$keyBindings(settings), "a mod's array is kept in its order");
        assertTrue(legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding.mcc$registered().contains(own[2]));
    }

    @Test
    void theOrderOf1122sConstructor() {
        var s = new legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings();
        var keys = legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings.mcc$get$keyBindings(s);
        assertSame(s.keyBindSprint, keys[8]);
        assertSame(s.keyBindDrop, keys[9]);
        assertSame(s.keyBindFullscreen, keys[18]);
        assertSame(s.keyBindSwapHands, keys[20]);
        assertSame(s.keyBindAdvancements, keys[23]);
        assertSame(s.keyBindsHotbar[0], keys[24]);
        assertSame(s.keyBindsHotbar[8], keys[32]);
    }

    @Test
    void keysAreSortedAsThePlayerReadsThem() {
        KeyBinding pick = new KeyBinding("key.pickItem", -98, "key.categories.gameplay"), list = new KeyBinding("key.playerlist", 15, "key.categories.gameplay");
        assertTrue(list.compareTo(pick) < 0, "List Players comes before Pick Block");
    }
}
