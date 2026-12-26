package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.src.ModTextureAnimation;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureManager;
import org.junit.jupiter.api.Test;

/** ModLoader's animated tile is painted on the sheet the mod names, not on the game's sheet of the same tile number. */
class ModTextureAnimation147Test {
    private static final class Engine extends TextureManager {
        final List<String> bound = new ArrayList<>();

        @Override
        public void bindTexture(String path) {
            bound.add(path);
        }
    }

    private static String sheet(ModTextureAnimation fx) {
        Engine engine = new Engine();
        fx.bindImage(engine);
        assertEquals(1, engine.bound.size());
        return engine.bound.get(0);
    }

    @Test
    void theSheetIsTheOneTheModNames() {
        var strip = new BufferedImage(16, 32, BufferedImage.TYPE_INT_ARGB);
        strip.setRGB(0, 16, 0xFF112233);
        var fx = new ModTextureAnimation(48, 1, "/mod/textures/terrain_0.png", strip, 1);
        assertEquals("/mod/textures/terrain_0.png", sheet(fx));
        assertEquals(48, fx.iconIndex);
        fx.onTick();
        assertArrayEquals(new byte[] {0x11, 0x22, 0x33, -1}, java.util.Arrays.copyOf(fx.imageData, 4));
        assertEquals("/terrain.png", sheet(new ModTextureAnimation(3, 0, strip, 1)));
        assertEquals("/gui/items.png", sheet(new ModTextureAnimation(3, 1, strip, 1)));
        assertEquals("/gui/items.png", sheet(new ModTextureAnimation(3, 2, 1, strip, 1)));
    }

    /** A mod's animation that names its strip as the target and binds the sheet itself, by the id the engine gives for the path. */
    private static final class OwnBinding extends ModTextureAnimation {
        OwnBinding(int icon, BufferedImage strip) {
            super(icon, 1, "/mod/textures/blink.png", strip, 12);
        }

        @Override
        public void bindImage(TextureManager engine) {
            engine.mcc$noteBinding(engine.getTexture("/mod/textures/terrain.png"));
        }
    }

    @Test
    void aSubclassThatBindsTheSheetItselfDecides() {
        org.kylebeep.legacyconnector.GameForTests.boot();
        var strip = new BufferedImage(16, 32, BufferedImage.TYPE_INT_ARGB);
        for (int tile : new int[] {20, 25}) {
            var fx = new OwnBinding(tile, strip);
            assertEquals("/mod/textures/terrain.png", Animations147.sheetOf(fx));
            assertEquals("legacy147:blocks/mod_textures_terrain_png/" + tile, SpriteSheets147.spriteId(Animations147.sheetOf(fx), fx.iconIndex, true));
        }
    }
}
