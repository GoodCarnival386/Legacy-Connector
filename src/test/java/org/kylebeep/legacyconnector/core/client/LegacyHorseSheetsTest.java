package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The 128x128 horse skins of 1.6 to 1.12 from the 64x64 ones of 1.21.1. */
class LegacyHorseSheetsTest {
    private static final int SEAT = 0xFF804020, STRAP = 0xFF603010, SOLE = 0xFF101010, COAT = 0xFFE0E0E0, EYE = 0xFF0000FF, TIP = 0xFF00FF00;

    private static void fill(BufferedImage image, int scale, int x, int y, int w, int h, int argb) {
        for (int j = y * scale; j < (y + h) * scale; j++) for (int i = x * scale; i < (x + w) * scale; i++) image.setRGB(i, j, argb);
    }

    /** A new skin: the coat, a right eye, a saddle seat, a stirrup strap, a hoof's sole and the tip of the tail. */
    private static BufferedImage skin(int scale) {
        BufferedImage image = new BufferedImage(64 * scale, 64 * scale, BufferedImage.TYPE_INT_ARGB);
        fill(image, scale, 0, 32, 64, 32, COAT);
        fill(image, scale, 48, 21, 16, 15, COAT);
        fill(image, scale, 56, 21, 4, 4, SOLE);
        fill(image, scale, 0, 20, 26, 5, COAT);
        fill(image, scale, 0, 20, 7, 5, EYE);
        fill(image, scale, 35, 0, 10, 9, SEAT);
        fill(image, scale, 32, 11, 1, 4, STRAP);
        fill(image, scale, 49, 36, 3, 4, TIP);
        return image;
    }

    @Test
    void everyFaceTakesThePictureOfTheSamePlaceOfTheHorse() {
        for (int s : new int[] {1, 2}) {
            BufferedImage old = LegacyHorseSheets.compose(skin(s));
            assertEquals(128 * s, old.getWidth());
            assertEquals(EYE, old.getRGB(3 * s, 9 * s), "right side of the head");
            assertEquals(COAT, old.getRGB(14 * s, 9 * s), "left side of the head");
            assertEquals(COAT, old.getRGB(30 * s, 62 * s), "chest");
            assertEquals(SEAT, old.getRGB(93 * s, 4 * s), "seat of the saddle");
            assertEquals(STRAP, old.getRGB(71 * s, 3 * s), "strap of the left stirrup");
            assertEquals(COAT, old.getRGB(88 * s, 31 * s), "the thigh has no hoof under it");
            assertEquals(SOLE, old.getRGB(88 * s, 53 * s), "the hoof has");
            // the tip's box lies along z: the end of the tail is its back (u 24 + 7 + 3 + 7, v 3 + 7)
            assertEquals(TIP, old.getRGB(42 * s, 11 * s), "end of the tail");
            assertEquals(0, old.getRGB(100 * s, 100 * s), "nothing of the old model is there");
        }
    }

    @Test
    void anOldSheetUnderTheGamesNameStaysAsItIs() throws IOException {
        BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        fill(image, 1, 0, 34, 68, 34, COAT);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        assertArrayEquals(png.toByteArray(), LegacyHorseSheets.compose(png.toByteArray()));
    }

    @Test
    void aSkinReadFromTheGamesOwnFileIsTheOldSheetToo() throws IOException {
        var skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        fill(skin, 1, 0, 0, 64, 64, 0xFF808080);
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(skin, "png", bytes);
        byte[] png = bytes.toByteArray();
        String horse = "textures/entity/horse/horse_white.png";
        var sheet = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(LegacyHorseSheets.oldSheet("minecraft", horse, png)));
        assertEquals(128, sheet.getWidth());
        org.junit.jupiter.api.Assertions.assertSame(png, LegacyHorseSheets.oldSheet("examplemod", horse, png));
        org.junit.jupiter.api.Assertions.assertSame(png, LegacyHorseSheets.oldSheet("minecraft", "textures/entity/pig/pig.png", png));
    }

    @Test
    void onlyTheGamesHorseSkins() {
        assertEquals("textures/entity/legacy/horse/horse_white.png", LegacyHorseSheets.sheetOf("textures/entity/horse/horse_white.png"));
        assertEquals("textures/entity/legacy/horse/armor/horse_armor_gold.png", LegacyHorseSheets.sheetOf("textures/entity/horse/armor/horse_armor_gold.png"));
        assertNull(LegacyHorseSheets.sheetOf("textures/entity/horse/unicorn.png"));
        assertNull(LegacyHorseSheets.sheetOf("textures/entity/bat.png"));
    }
}
