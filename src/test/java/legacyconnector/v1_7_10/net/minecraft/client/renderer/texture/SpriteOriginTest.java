package legacyconnector.v1_7_10.net.minecraft.client.renderer.texture;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** An icon's place on the atlas in pixels, from the UVs the modern atlas gave it: what 1.7.10's stitcher wrote into the sprite. */
class SpriteOriginTest {
    @Test
    void theOriginIsTheFirstPixelOfTheSpan() {
        for (int x = 0; x < 1024; x += 16) {
            assertEquals(x, TextureAtlasSprite.mcc$origin(x / 1024F, (x + 16) / 1024F, 16, -1));
        }
        for (int y = 0; y < 512; y += 32) {
            assertEquals(y, TextureAtlasSprite.mcc$origin(y / 512F, (y + 32) / 512F, 32, -1));
        }
    }

    @Test
    void aSpriteThatIsNotStitchedKeepsItsOwn() {
        assertEquals(7, TextureAtlasSprite.mcc$origin(0, 0, 16, 7));
        assertEquals(7, TextureAtlasSprite.mcc$origin(0, 1, 0, 7));
    }
}
