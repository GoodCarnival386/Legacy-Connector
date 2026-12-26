package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.junit.jupiter.api.Test;

/** #310: pictures a 1.4.7 mod writes over placeholder tiles of its sheet with OpenGL. */
class SheetWrites147Test {
    private static final int RGBA = 0x1908, BGRA = 0x80E1, UNSIGNED_BYTE = 0x1401;

    @Test
    void theTilesARectangleTouches() {
        assertArrayEquals(new int[] {129}, SheetWrites147.tiles(16, 128, 16, 16, 16));
        assertArrayEquals(new int[] {0, 1, 16, 17}, SheetWrites147.tiles(8, 8, 16, 16, 16));
        assertArrayEquals(new int[] {255}, SheetWrites147.tiles(480, 480, 32, 32, 32));
        assertArrayEquals(new int[0], SheetWrites147.tiles(0, 256, 16, 16, 16), "below the sixteenth row");
        assertArrayEquals(new int[0], SheetWrites147.tiles(0, 0, 0, 16, 16));
    }

    /** Red, then half transparent blue, after a header the buffer's position skips. */
    @Test
    void theColoursOfAnUpload() {
        byte[] rgba = {9, 9, 9, 9, (byte) 255, 0, 0, (byte) 255, 0, 0, (byte) 255, (byte) 128};
        ByteBuffer bytes = ByteBuffer.wrap(rgba).position(4);
        assertArrayEquals(new int[] {0xFF0000FF, 0x80FF0000}, SheetWrites147.pixels(bytes, 2, 1, RGBA, UNSIGNED_BYTE));
        assertArrayEquals(new int[] {0xFFFF0000, 0x800000FF}, SheetWrites147.pixels(bytes, 2, 1, BGRA, UNSIGNED_BYTE));
        assertArrayEquals(new int[] {0xFF0000FF}, SheetWrites147.pixels(IntBuffer.wrap(new int[] {0xFFFF0000}), 1, 1, BGRA, 0x8367));
        assertNull(SheetWrites147.pixels(bytes, 3, 1, RGBA, UNSIGNED_BYTE), "too few pixels");
        assertNull(SheetWrites147.pixels(bytes, 1, 1, 0x1907, UNSIGNED_BYTE), "three bytes a pixel");
    }
}
