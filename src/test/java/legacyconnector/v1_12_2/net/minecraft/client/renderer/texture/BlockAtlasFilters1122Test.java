package legacyconnector.v1_12_2.net.minecraft.client.renderer.texture;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod that sets the block atlas' filter for its own drawing and restores it (1.12.2's AbstractTexture) gives the game's own state back. */
class BlockAtlasFilters1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static String state(AbstractTexture t) {
        return t.blur + " " + t.mipmap;
    }

    @Test
    void restoreGivesTheBlocksTheirMipmapsBack() {
        TextureMap blocks = TextureMap.mcc$blocks();
        for (int turn = 0; turn < 2; turn++) {
            blocks.setBlurMipmap(false, false);
            assertEquals("false false", state(blocks));
            blocks.restoreLastBlurMipmap();
            assertEquals("false true", state(blocks));
        }
        // a filter a mod left behind is what the next one gives back, as in 1.12.2
        blocks.setBlurMipmapDirect(true, false);
        blocks.setBlurMipmap(false, false);
        blocks.restoreLastBlurMipmap();
        assertEquals("true false", state(blocks));
        blocks.setBlurMipmapDirect(false, true);
        blocks.setBlurMipmap(true, true);
        blocks.restoreLastBlurMipmap();
        assertEquals("false true", state(blocks));
    }

    @Test
    void aModsOwnMapStartsWithoutMipmaps() {
        TextureMap own = new TextureMap("textures/own");
        own.setBlurMipmap(true, false);
        own.restoreLastBlurMipmap();
        assertEquals("false false", state(own));
    }
}
