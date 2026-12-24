package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_18_2.migrate.LegacyKeybindComponent1182;

/** An old mod's text that names a key is saved and compared as the game's own; without the game's keys it reads the same. */
class KeyText1192Test {
    @Test
    void itIsTheGamesOwnKindEverywhereElse() {
        Component game = Component.keybind("key.jump");
        for (Component old : new Component[] {KeyText1192.keybind("key.jump"), new LegacyKeybindComponent1182("key.jump")}) {
            assertEquals(game.getString(), old.getString());
            assertEquals(game.getContents(), old.getContents());
            assertEquals(ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, game).getOrThrow(),
                    ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, old).getOrThrow());
        }
        assertEquals(game.getString(), new LegacyKeybindComponent1182("key.jump").getNestedComponent().getString());
    }
}
