package org.kylepitcock.legacyconnector.core.pack;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/** The default water colour (0x3F76E4) multiplied into a grey water texture. */
final class WaterTint {
    private WaterTint() {}

    /**
     * The PNG tinted, alpha kept. The result is a true colour image: vanilla's water textures are palette and grey-alpha PNGs, and a colour written
     * into an image of those types is mapped back to the nearest grey it holds.
     */
    static byte[] apply(byte[] png) throws IOException {
        BufferedImage grey = ImageIO.read(new ByteArrayInputStream(png));
        if (grey == null) throw new IOException("not an image");
        BufferedImage image = new BufferedImage(grey.getWidth(), grey.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int p = grey.getRGB(x, y);
                int r = ((p >> 16) & 255) * 0x3F / 255, g = ((p >> 8) & 255) * 0x76 / 255, b = (p & 255) * 0xE4 / 255;
                image.setRGB(x, y, (p & 0xFF000000) | r << 16 | g << 8 | b);
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }
}
