package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.IntUnaryOperator;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Ores on old sand, and on a rock like the old stone. Made-up textures stand in for the game's. */
class OresOnOldGroundTest {
    private static final String ORE = "assets/mymod/textures/blocks/ores/oreSalt.png", BLOCK = "assets/mymod/textures/blocks/salt.png";

    private static boolean light(int i) {
        return Integer.bitCount(i * 0x9E3779B9 >>> 20) % 2 == 0;
    }

    private static int grey(int v) {
        return 0xFF000000 | v << 16 | v << 8 | v;
    }

    /** Old sand, and old stone in four greys. */
    private static int sand(int i) {
        return 0xFF000000 | 200 + i % 20 << 16 | 190 + i % 17 << 8 | 140 + i % 13;
    }

    private static int stone(int i) {
        return grey((light(i) ? 134 : 112) + i % 2 * 4);
    }

    private static byte[] png(IntUnaryOperator pixel) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        // a red lump of ore in the middle
        for (int i = 0; i < 256; i++) img.setRGB(i % 16, i / 16, i % 16 > 5 && i % 16 < 10 && i / 16 > 5 && i / 16 < 10 ? 0xFFFF0000 : pixel.applyAsInt(i));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private static TextureModernizer table() {
        StringBuilder s = new StringBuilder("B sand block/sand "), stone = new StringBuilder("B stone block/stone "), bits = new StringBuilder();
        for (int i = 0; i < 256; i++) {
            s.append(String.format("%02x", TextureModernizer.fingerprint(sand(i), i)));
            stone.append(String.format("%02x", TextureModernizer.fingerprint(stone(i), i)));
        }
        for (int i = 0; i < 256; i += 4) bits.append(Integer.toHexString((light(i) ? 8 : 0) | (light(i + 1) ? 4 : 0) | (light(i + 2) ? 2 : 0) | (light(i + 3) ? 1 : 0)));
        return TextureModernizer.forTable(s + "\n" + stone + "\nP stone " + bits + "\n");
    }

    @Test
    void anOreInSandIsModernizedWhereTheOrePassKnowsOnlyRocks() throws IOException {
        TextureModernizer m = table();
        var hit = m.classify(ORE, png(OresOnOldGroundTest::sand), true);
        assertNotNull(hit);
        assertEquals("block/sand", hit.modern());
        assertNull(m.classify(ORE, png(OresOnOldGroundTest::stone), true), "stone is the ore pass's");
        assertEquals("block/stone", m.classify(BLOCK, png(OresOnOldGroundTest::stone), true).modern());
    }

    @Test
    void anOreOnStoneInOtherGreysIsRecognisedByItsPattern() throws IOException {
        TextureModernizer m = table();
        byte[] near = png(i -> stone(i) + 0x030303), own = png(i -> grey(i / 16 % 2 == 0 ? 134 + i % 3 : 112 + i % 3));
        var hit = m.classify(ORE, near, false);
        assertNotNull(hit);
        assertEquals("block/stone", hit.modern());
        assertNull(m.classify(ORE, near, true), "1.7.10's ores: the ore pass");
        assertNull(m.classify(BLOCK, near, false), "only ores");
        assertNull(m.classify(ORE, own, false), "another dimension's rock");
        assertNull(m.classify(ORE, png(i -> stone(i) + 0x000016), false), "a bluish rock painted over the old stone");
        byte[] made = m.apply(hit, near, name -> {
            try {
                return png(i -> 0xFF010203);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(made));
        assertEquals(0xFF010203, img.getRGB(0, 0));
        assertEquals(0xFFFF0000, img.getRGB(7, 7));
    }
}
