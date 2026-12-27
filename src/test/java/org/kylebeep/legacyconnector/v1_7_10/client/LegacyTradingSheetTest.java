package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** The trading window mods up to 1.13.2 blit (176x166 on a 256x256 sheet), made from today's 512x256 one with its list of trades. */
class LegacyTradingSheetTest {
    @org.junit.jupiter.api.BeforeAll
    static void gameFolder(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    private static final int PANEL = 0xFFC6C6C6;

    /** Every pixel says where it is, except the plain panel around the slots. */
    private static BufferedImage window() {
        BufferedImage image = new BufferedImage(512, 256, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 166; y++) {
            for (int x = 0; x < 276; x++) image.setRGB(x, y, at(x, y));
        }
        for (int y = 18; y < 82; y++) {
            for (int x = 104; x < 272; x++) if (x < 130 || x >= 246 || y < 31 || y >= 61) image.setRGB(x, y, PANEL);
        }
        return image;
    }

    private static int at(int x, int y) {
        return 0xFF000000 | x << 8 | y;
    }

    private static BufferedImage plain(int w, int h, int colour) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setRGB(x, y, colour);
        return image;
    }

    @Test
    void theWindowKeepsItsOldLayout() {
        BufferedImage sheet = LegacyGuiTextures.tradingSheet(window(), plain(28, 21, 0xFFFF0000), plain(12, 17, 0xFF80A0C0), plain(12, 17, 0xFFFFFFFF), plain(12, 17, 0xFF204060), null);
        assertEquals(256, sheet.getWidth());
        assertEquals(256, sheet.getHeight());
        assertEquals(at(2, 90), sheet.getRGB(2, 90), "the left border");
        assertEquals(at(275, 165), sheet.getRGB(175, 165), "the right border");
        assertEquals(at(108, 84), sheet.getRGB(8, 84), "the player's inventory");
        assertEquals(at(136, 37), sheet.getRGB(36, 53), "the first payment slot");
        assertEquals(at(162, 37), sheet.getRGB(62, 53), "the second payment slot");
        assertEquals(at(220, 37), sheet.getRGB(120, 53), "the result slot");
        assertEquals(at(190, 45), sheet.getRGB(90, 61), "the arrow between them");
        assertEquals(at(190, 45), sheet.getRGB(90, 31), "the arrow of the trade shown");
        assertEquals(PANEL, sheet.getRGB(40, 30), "no slot where the trade is shown");
        assertEquals(0, sheet.getRGB(200, 100), "nothing right of the window");
        assertEquals(0xFFFF0000, sheet.getRGB(212, 0), "the crossed arrow");
        assertEquals(0xFF80A0C0, sheet.getRGB(176, 1));
        assertEquals(0xFFFFFFFF, sheet.getRGB(188, 1), "under the mouse");
        assertEquals(0xFF405060, sheet.getRGB(200, 1), "no further trade");
        assertEquals(0xFF204060, sheet.getRGB(176, 20), "back");
        assertEquals(0xFF102030, sheet.getRGB(200, 20), "no trade before");
    }

    @Test
    void onlyTheGamesOldNameIsSentThere() {
        assertEquals("minecraft:textures/gui/legacy_villager.png", TextureLocations.modern("minecraft", "textures/gui/container/villager.png").toString());
        assertEquals("example:textures/gui/container/villager.png", TextureLocations.modern("example", "textures/gui/container/villager.png").toString());
    }
}
