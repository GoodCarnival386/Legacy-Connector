package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class LegacyMapIconTest {
    private static byte[] png(int size, int... pixels) throws Exception {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < pixels.length; i++) image.setRGB(i % size, i / size, pixels[i]);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    @Test
    void theMarkingsLieOverThePaperInTheMapsColour() throws Exception {
        byte[] drawn = LegacyMapIcon.compose(png(2, 0xFFFCFCF2, 0xFFFCFCF2, 0, 0xFFA7A848), png(2, 0xFFFFFFFF, 0, 0, 0));
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(drawn));
        assertEquals(0xFF46402E, image.getRGB(0, 0));
        assertEquals(0xFFFCFCF2, image.getRGB(1, 0));
        assertEquals(0, image.getRGB(0, 1) >>> 24);
        assertEquals(0xFFA7A848, image.getRGB(1, 1));
    }

    @Test
    void onlyTheDrawnMapsNameIsReplaced() {
        assertEquals("legacyconnector:item/legacy_map_filled", LegacyMapIcon.sprite("map_filled"));
        assertNull(LegacyMapIcon.sprite("map_empty"));
    }
}
