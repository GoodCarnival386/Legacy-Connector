package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** An old mod that reads one of the game's greyscale textures with ImageIO gets the values that are in the file. */
class GreyPngTest {
    /** One row of pixels, {@code row} as stored. */
    private static byte[] png(int width, int depth, int type, byte[] row, byte[] clear) throws IOException {
        var out = new ByteArrayOutputStream();
        out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
        chunk(out, "IHDR", new byte[] {0, 0, 0, (byte) width, 0, 0, 0, 1, (byte) depth, (byte) type, 0, 0, 0});
        if (clear != null) chunk(out, "tRNS", clear);
        var packed = new ByteArrayOutputStream();
        try (var z = new DeflaterOutputStream(packed)) {
            z.write(0);
            z.write(row);
        }
        chunk(out, "IDAT", packed.toByteArray());
        chunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, String type, byte[] data) throws IOException {
        var body = new ByteArrayOutputStream();
        body.write(type.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        body.write(data);
        var crc = new CRC32();
        crc.update(body.toByteArray());
        var d = new DataOutputStream(out);
        d.writeInt(data.length);
        d.write(body.toByteArray());
        d.writeInt((int) crc.getValue());
    }

    private static int[] read(byte[] png) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        return image.getRGB(0, 0, image.getWidth(), 1, null, 0, image.getWidth());
    }

    @Test
    void theStoredGreyIsRead() throws IOException {
        byte[] grey = png(2, 8, 0, new byte[] {(byte) 147, 20}, null);
        assertArrayEquals(new int[] {0xFF939393, 0xFF141414}, read(GreyPng.coloured(grey)));
        assertArrayEquals(new int[] {0x80939393, 0x00141414}, read(GreyPng.coloured(png(2, 8, 4, new byte[] {(byte) 147, (byte) 0x80, 20, 0}, null))));
    }

    @Test
    void smallDepthsAndTheSeeThroughValueToo() throws IOException {
        assertArrayEquals(new int[] {0xFFFFFFFF, 0xFF000000}, read(GreyPng.coloured(png(2, 1, 0, new byte[] {(byte) 0x80}, null))));
        assertArrayEquals(new int[] {0xFF333333, 0xFFAAAAAA}, read(GreyPng.coloured(png(2, 4, 0, new byte[] {0x3A}, null))));
        int[] cut = read(GreyPng.coloured(png(2, 8, 0, new byte[] {(byte) 147, 20}, new byte[] {0, 20})));
        assertEquals(0xFF939393, cut[0]);
        assertEquals(0, cut[1] >>> 24);
    }

    @Test
    void colouredFilesStayAsTheyAre() throws IOException {
        byte[] rgb = png(1, 8, 2, new byte[] {1, 2, 3}, null);
        assertSame(rgb, GreyPng.coloured(rgb));
        byte[] text = {1, 2, 3};
        assertSame(text, GreyPng.coloured(text));
    }
}
