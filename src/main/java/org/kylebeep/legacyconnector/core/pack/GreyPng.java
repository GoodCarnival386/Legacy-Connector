package org.kylebeep.legacyconnector.core.pack;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

/**
 * Today's game keeps over a hundred of its textures (grass, stone, bedrock, anvil, banner patterns) as greyscale PNGs; 1.7.10 and 1.12.2 had none. Their
 * mods read an image with ImageIO and take its pixels with {@code getRGB}, and Java takes grey values as linear light: the grass in a mod's own model came
 * out a third too bright. Old code is handed such a file of the game as the same picture in colour. A mod's own greyscale file was brightened in the old
 * game as well and stays as it is.
 */
public final class GreyPng {
    private GreyPng() {}

    /** {@code png}, or the same picture stored in colour when it is a greyscale PNG. */
    public static byte[] coloured(byte[] png) {
        if (png == null || !isGrey(png)) return png;
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
            if (image == null) return png;
            var raster = image.getRaster();
            int depth = png[24], bands = raster.getNumBands(), top = (1 << depth) - 1, clear = depth <= 8 ? clearGrey(png) : -1;
            boolean packed = image.getColorModel() instanceof IndexColorModel;
            BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int sample = raster.getSample(x, y, 0);
                    int grey = packed ? image.getRGB(x, y) & 255 : depth > 8 ? sample >> 8 : sample * 255 / top;
                    int alpha = bands > 1 ? depth > 8 ? raster.getSample(x, y, 1) >> 8 : raster.getSample(x, y, 1) : sample == clear ? 0 : 255;
                    out.setRGB(x, y, alpha << 24 | grey << 16 | grey << 8 | grey);
                }
            }
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException | RuntimeException e) {
            return png;
        }
    }

    /** {@link #coloured(byte[])} for a file opened as a stream; {@code in} is closed when it is read here. */
    public static InputStream coloured(InputStream in, String path) throws IOException {
        if (in == null || !path.endsWith(".png")) return in;
        try (in) {
            return new ByteArrayInputStream(coloured(in.readAllBytes()));
        }
    }

    /** Colour type 0 (grey) or 4 (grey and alpha) in the header. */
    static boolean isGrey(byte[] png) {
        return png.length > 33 && png[0] == (byte) 0x89 && png[1] == 'P' && png[2] == 'N' && png[3] == 'G' && (png[25] == 0 || png[25] == 4);
    }

    /** The one grey value a tRNS chunk makes see-through (ImageIO drops it), or -1. */
    private static int clearGrey(byte[] png) {
        if (png[25] != 0) return -1;
        for (int at = 8; at + 12 <= png.length; ) {
            int length = (png[at] & 255) << 24 | (png[at + 1] & 255) << 16 | (png[at + 2] & 255) << 8 | png[at + 3] & 255;
            String type = new String(png, at + 4, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if (type.equals("tRNS") && length == 2) return (png[at + 8] & 255) << 8 | png[at + 9] & 255;
            if (type.equals("IDAT") || length < 0) return -1;
            at += length + 12;
        }
        return -1;
    }
}
