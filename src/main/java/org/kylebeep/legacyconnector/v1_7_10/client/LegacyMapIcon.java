package org.kylebeep.legacyconnector.v1_7_10.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

/**
 * Up to 1.10 the icon of a drawn map was one picture, the paper with its markings. Since 1.11 the markings are a second, white layer the item colours, so
 * a mod item that borrows the map's icon showed a blank sheet (#665). The old name resolves to the two put together, in the colour of a plain map.
 */
public final class LegacyMapIcon {
    /** The colour of a map without one of its own ({@code MapItemColor.DEFAULT}). */
    private static final int MARKINGS = 0x46402E;

    private LegacyMapIcon() {
    }

    /** The sprite a legacy item icon name resolves to, or null when it is not the drawn map's. */
    public static String sprite(String bareName) {
        return bareName.equals("map_filled") ? "legacyconnector:item/legacy_map_filled" : null;
    }

    public static void contribute(Map<String, Supplier<byte[]>> out) {
        byte[] paper = LegacySprites.vanillaTexture("textures/item/filled_map.png");
        if (paper == null) return;
        byte[] drawn = paper;
        try {
            byte[] markings = LegacySprites.vanillaTexture("textures/item/filled_map_markings.png");
            if (markings != null) drawn = compose(paper, markings);
        } catch (IOException | RuntimeException e) {
            // a resource pack's picture that cannot be read: the paper alone
        }
        byte[] png = drawn;
        out.put("assets/legacyconnector/textures/item/legacy_map_filled.png", () -> png);
    }

    /** The markings over the paper; of two sizes (a resource pack) the larger one counts. */
    static byte[] compose(byte[] paper, byte[] markings) throws IOException {
        BufferedImage below = ImageIO.read(new ByteArrayInputStream(paper)), above = ImageIO.read(new ByteArrayInputStream(markings));
        if (below == null || above == null) throw new IOException("not a picture");
        int size = Math.max(below.getWidth(), above.getWidth());
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) image.setRGB(x, y, over(pixel(below, x, y, size), pixel(above, x, y, size)));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static int pixel(BufferedImage image, int x, int y, int size) {
        return image.getRGB(x * image.getWidth() / size, Math.min(image.getHeight() - 1, y * image.getWidth() / size));
    }

    private static int over(int below, int above) {
        int a = above >>> 24;
        if (a == 0) return below;
        int out = Math.max(below >>> 24, a) << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int mark = (above >> shift & 255) * (MARKINGS >> shift & 255) / 255;
            out |= (mark * a + (below >> shift & 255) * (255 - a)) / 255 << shift;
        }
        return out;
    }
}
