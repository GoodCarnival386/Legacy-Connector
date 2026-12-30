package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** After the atlas is built the map's own list has every registered sprite: CodeChickenLib finds the sprite at a texture position in it (pipe items had none). */
class StitchedSprites1122Test {
    @SuppressWarnings("unchecked")
    private static Map<String, TextureAtlasSprite> listed(TextureMap map) throws Exception {
        var field = TextureMap.class.getDeclaredField("mapUploadedSprites");
        field.setAccessible(true);
        return (Map<String, TextureAtlasSprite>) field.get(map);
    }

    @Test
    void aRegisteredSpriteIsListedOnceTheAtlasIsBuilt() throws Exception {
        GameForTests.boot();
        var map = new TextureMap("textures");
        var name = new ResourceLocation("testmod", "pipes/blank_pipe");
        var sprite = map.registerSprite(name);
        assertEquals(null, listed(map).get(name.toString()), "not before");
        map.mcc$place(n -> null);
        assertSame(sprite, listed(map).get(name.toString()));
        var again = new TextureAtlasSprite[1];
        map.mcc$stitchPre(() -> again[0] = map.registerSprite(name));
        assertNotSame(sprite, again[0], "each load of the atlas makes its sprites anew");
        map.mcc$place(n -> null);
        assertSame(again[0], listed(map).get(name.toString()));
    }
}
