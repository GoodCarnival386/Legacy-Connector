package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Art an old mod keeps in the minecraft namespace for blocks of later versions must not cover today's vanilla texture of that block. */
class LaterVanillaTexturesTest {
    private static final String T = "assets/minecraft/textures/";

    private static Map<String, byte[]> convert(LegacyResourceConverter converter, String... files) {
        for (String file : files) converter.accept(T + file, new byte[] {1});
        return converter.finish();
    }

    @Test
    void aDoorThatCameAfterTheModsGameStaysTheModsOwn() {
        var out = convert(new LegacyResourceConverter().keepLaterVanilla(true), "blocks/door_jungle_upper.png", "blocks/door_jungle_upper.png.mcmeta", "items/door_jungle.png");
        assertTrue(out.containsKey(T + "blocks/door_jungle_upper.png"));
        assertFalse(out.containsKey(T + "block/jungle_door_top.png"));
        assertFalse(out.containsKey(T + "block/jungle_door_top.png.mcmeta"));
        assertFalse(out.containsKey(T + "item/jungle_door.png"));
    }

    @Test
    void aTextureTheModsGameHadIsReplacedAsItWas() {
        var out = convert(new LegacyResourceConverter().keepLaterVanilla(true), "blocks/sponge.png", "items/door_iron.png");
        assertEquals(1, out.get(T + "block/sponge.png").length);
        assertTrue(out.containsKey(T + "item/iron_door.png"));
    }

    @Test
    void aFileTodaysGameDoesNotHaveIsStillCopied() {
        assertTrue(convert(new LegacyResourceConverter().keepLaterVanilla(true), "blocks/mymod/crystal.png").containsKey(T + "block/mymod/crystal.png"));
    }

    @Test
    void theModsVersionDecides() {
        // 1.12.2 had the doors of the other woods, but no copper
        var out = convert(new LegacyResourceConverter().keepLaterVanilla(false), "blocks/door_jungle_upper.png", "blocks/copper_block.png");
        assertTrue(out.containsKey(T + "block/jungle_door_top.png"));
        assertFalse(out.containsKey(T + "block/copper_block.png"));
    }
}
