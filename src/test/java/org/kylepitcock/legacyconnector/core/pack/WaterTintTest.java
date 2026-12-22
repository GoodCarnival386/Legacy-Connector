package org.kylepitcock.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class WaterTintTest {
    /** A palette PNG, as vanilla's water_still and water_flow are: two greys at alpha 0xB4. */
    @Test
    void aGreyPaletteTextureBecomesBlue() throws Exception {
        byte[] grey = {(byte) 0xA5, (byte) 0xFF};
        byte[] alpha = {(byte) 0xB4, (byte) 0xB4};
        BufferedImage image = new BufferedImage(2, 1, BufferedImage.TYPE_BYTE_INDEXED, new IndexColorModel(8, 2, grey, grey, grey, alpha));
        image.getRaster().setSample(1, 0, 0, 1);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        BufferedImage tinted = ImageIO.read(new ByteArrayInputStream(WaterTint.apply(png.toByteArray())));
        assertEquals(0xB43F76E4, tinted.getRGB(1, 0));
        assertEquals(0xB4284C93, tinted.getRGB(0, 0));
    }
}
