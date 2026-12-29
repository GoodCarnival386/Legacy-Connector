package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.joml.Matrix4f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/** Pixels from memory as GL 1.x read them, and the place of the raster position. */
class PixelTransferTest {
    private static final PixelTransfer.Store STORE = PixelTransfer.Store.DEFAULT;

    @AfterEach
    void reset() {
        PixelTransfer.reset();
    }

    private static ByteBuffer bytes(int... values) {
        ByteBuffer b = ByteBuffer.allocate(values.length).order(ByteOrder.nativeOrder());
        for (int i = 0; i < values.length; i++) b.put(i, (byte) values[i]);
        return b;
    }

    @Test
    void formatsPutTheirComponentsWhereTheyBelong() {
        assertArrayEquals(new float[] {1, 0, 0.2F, 1}, PixelTransfer.read(bytes(255, 0, 51), 1, 1, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, STORE), 1e-6F);
        assertArrayEquals(new float[] {0.2F, 0, 1, 0.4F}, PixelTransfer.read(bytes(255, 0, 51, 102), 1, 1, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, STORE), 1e-6F);
        assertArrayEquals(new float[] {0.2F, 0.2F, 0.2F, 0.4F}, PixelTransfer.read(bytes(51, 102), 1, 1, GL11.GL_LUMINANCE_ALPHA, GL11.GL_UNSIGNED_BYTE, STORE), 1e-6F);
        assertArrayEquals(new float[] {0, 0, 0, 0.2F}, PixelTransfer.read(bytes(51), 1, 1, GL11.GL_ALPHA, GL11.GL_UNSIGNED_BYTE, STORE), 1e-6F);
    }

    @Test
    void packedTypesAreReadFromTheRightEnd() {
        ByteBuffer one = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder());
        one.putInt(0, 0x33FF0066);
        assertArrayEquals(new float[] {0.2F, 1, 0, 0.4F}, PixelTransfer.read(one, 1, 1, GL11.GL_RGBA, GL12.GL_UNSIGNED_INT_8_8_8_8, STORE), 1e-6F);
        assertArrayEquals(new float[] {1, 0, 0.4F, 0.2F}, PixelTransfer.read(one, 1, 1, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, STORE), 1e-6F);
        one.putShort(0, (short) (31 << 11 | 63));
        assertArrayEquals(new float[] {1, 1 / 63F, 1, 1}, PixelTransfer.read(one, 1, 1, GL11.GL_RGB, GL12.GL_UNSIGNED_SHORT_5_6_5, STORE), 1e-6F);
    }

    /** Rows start at multiples of four bytes unless told otherwise; a part of a larger picture is named by its row length and what to skip. */
    @Test
    void rowsLieAsThePixelStoreSays() {
        ByteBuffer rows = bytes(255, 0, 0, 0, 0, 255, 0, 0);
        assertArrayEquals(new float[] {1, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 1, 0, 0, 1}, PixelTransfer.read(rows, 2, 2, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, STORE), 0);
        assertArrayEquals(new float[] {1, 0, 0, 1}, PixelTransfer.read(rows, 1, 1, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, new PixelTransfer.Store(1, 4, 1, 1, false, false)), 0);
        assertNull(PixelTransfer.read(rows, 2, 3, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, STORE), "too short");
        float[] bits = PixelTransfer.bits(bytes(0b10100000, 0, 0, 0), 4, 1, STORE);
        assertArrayEquals(new float[] {1, 0, 1, 0}, new float[] {bits[0], bits[4], bits[8], bits[12]}, 0);
    }

    /** The game leaves the row length and skips of its own uploads in the driver: only what the legacy code set counts, and a query gives that. */
    @Test
    void theStoreIsTheOneTheLegacyCodeSet() {
        assertEquals(STORE, PixelTransfer.Store.current());
        PixelTransfer.store(GL11.GL_UNPACK_ALIGNMENT, 1);
        PixelTransfer.store(GL11.GL_UNPACK_ROW_LENGTH, 4);
        PixelTransfer.store(GL11.GL_UNPACK_LSB_FIRST, 7);
        PixelTransfer.store(GL11.GL_UNPACK_ALIGNMENT, 3);
        PixelTransfer.store(GL11.GL_UNPACK_SKIP_ROWS, -1);
        PixelTransfer.store(GL11.GL_PACK_ALIGNMENT, 2);
        assertEquals(new PixelTransfer.Store(1, 4, 0, 0, false, true), PixelTransfer.Store.current(), "values GL refuses and the pack half change nothing");
        assertEquals(4, PixelTransfer.get(GL11.GL_UNPACK_ROW_LENGTH));
        assertTrue(Float.isNaN(PixelTransfer.get(GL11.GL_PACK_ALIGNMENT)));
        ClientArrays.push(1);
        PixelTransfer.store(GL11.GL_UNPACK_ROW_LENGTH, 9);
        ClientArrays.push(2);
        PixelTransfer.store(GL11.GL_UNPACK_SKIP_PIXELS, 5);
        ClientArrays.pop();
        assertEquals(new PixelTransfer.Store(1, 9, 0, 5, false, true), PixelTransfer.Store.current(), "saved without the pixel store");
        ClientArrays.pop();
        assertEquals(new PixelTransfer.Store(1, 4, 0, 0, false, true), PixelTransfer.Store.current());
    }

    @Test
    void scaleBiasAndMapsChangeThePixels() {
        assertFalse(PixelTransfer.active());
        PixelTransfer.set(GL11.GL_RED_SCALE, 0.5F);
        PixelTransfer.set(GL11.GL_BLUE_BIAS, 0.25F);
        assertTrue(PixelTransfer.active());
        assertArrayEquals(new float[] {0.5F, 1, 0.25F, 1}, PixelTransfer.read(bytes(255, 255, 0), 1, 1, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, STORE), 1e-6F);
        PixelTransfer.map(GL11.GL_PIXEL_MAP_R_TO_R, new float[] {0, 0.9F, 1});
        PixelTransfer.set(GL11.GL_MAP_COLOR, 1);
        assertEquals(0.9F, PixelTransfer.read(bytes(255, 255, 0), 1, 1, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, STORE)[0], 1e-6F);
        assertEquals(3, PixelTransfer.get(GL11.GL_PIXEL_MAP_R_TO_R_SIZE));
    }

    @Test
    void aDepthStaysADepthInAnUpload() {
        ByteBuffer half = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder()).putFloat(0, 0.5F);
        assertNull(PixelTransfer.upload(half, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT));
        PixelTransfer.set(GL11.GL_RED_SCALE, 0.5F);
        assertNull(PixelTransfer.upload(half, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT), "the colours' scale is not the depth's");
        assertEquals(GL11.GL_RGBA, PixelTransfer.upload(bytes(255, 0, 0, 255), 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE).format());
        PixelTransfer.set(GL11.GL_DEPTH_BIAS, 0.25F);
        PixelTransfer.Upload changed = PixelTransfer.upload(half, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT);
        assertEquals(GL11.GL_DEPTH_COMPONENT, changed.format());
        assertEquals(GL11.GL_FLOAT, changed.type());
        assertEquals(4, changed.pixels().remaining());
        assertEquals(0.75F, changed.pixels().getFloat(0));
    }

    @Test
    void aCopyIntoATextureTakesTheScales() {
        PixelTransfer.set(GL11.GL_RED_SCALE, 0.5F);
        PixelTransfer.set(GL11.GL_DEPTH_SCALE, 0.25F);
        PixelTransfer.Upload colours = PixelTransfer.copied(new float[] {1, 1, 0, 1, 0.5F, 0, 1, 0}, false);
        assertEquals(GL11.GL_RGBA, colours.format());
        float[] was = new float[8];
        colours.pixels().asFloatBuffer().get(was);
        assertArrayEquals(new float[] {0.5F, 1, 0, 1, 0.25F, 0, 1, 0}, was);
        PixelTransfer.Upload depths = PixelTransfer.copied(new float[] {1, 0, 0, 0, 0.5F, 0, 0, 0}, true);
        assertEquals(GL11.GL_DEPTH_COMPONENT, depths.format());
        float[] two = new float[2];
        depths.pixels().asFloatBuffer().get(two);
        assertArrayEquals(new float[] {0.25F, 0.125F}, two);
        assertEquals(1, PixelDraws.depthFormat(GL11.GL_DEPTH_COMPONENT));
        assertEquals(0, PixelDraws.depthFormat(GL11.GL_RGBA8));
        assertEquals(-1, PixelDraws.depthFormat(org.lwjgl.opengl.GL30.GL_DEPTH24_STENCIL8));
    }

    @Test
    void whatIsReadBackKnowsItsOwnScales() {
        PixelTransfer.set(GL11.GL_RED_SCALE, 0.5F);
        assertEquals(false, PixelTransfer.changes(GL11.GL_DEPTH_COMPONENT), "the colours' scale is not the depth's");
        PixelTransfer.reset();
        PixelTransfer.set(GL11.GL_DEPTH_SCALE, 0.5F);
        PixelTransfer.set(GL11.GL_DEPTH_BIAS, 0.25F);
        assertEquals(true, PixelTransfer.changes(GL11.GL_DEPTH_COMPONENT));
        assertEquals(false, PixelTransfer.changes(GL11.GL_RGBA));
        ByteBuffer out = ByteBuffer.allocate(16).order(ByteOrder.nativeOrder());
        assertEquals(true, PixelTransfer.write(new float[] {0.5F, 0, 0, 0, 1, 0, 0, 0}, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, 2, 1, PixelTransfer.Store.DEFAULT, out));
        assertEquals(0.5F, out.getFloat(0));
        assertEquals(0.75F, out.getFloat(4));
        assertEquals(true, PixelTransfer.write(new float[] {1.5F, 0, 0, 0}, GL11.GL_DEPTH_COMPONENT, GL11.GL_UNSIGNED_INT, 1, 1, PixelTransfer.Store.DEFAULT, out));
        assertEquals(-1, out.getInt(0), "a full depth is every bit");
        assertEquals(false, PixelTransfer.write(new float[4], GL11.GL_DEPTH_COMPONENT, GL11.GL_INT, 1, 1, PixelTransfer.Store.DEFAULT, out));
    }

    @Test
    void aStencilValueReadBackIsAnIndex() {
        PixelTransfer.set(GL11.GL_INDEX_SHIFT, 1);
        PixelTransfer.set(GL11.GL_INDEX_OFFSET, 3);
        assertEquals(true, PixelTransfer.changes(GL11.GL_STENCIL_INDEX));
        ByteBuffer out = ByteBuffer.allocate(16).order(ByteOrder.nativeOrder());
        // rows of four pixels, the first row and the first pixel left out
        PixelTransfer.Store store = new PixelTransfer.Store(1, 4, 1, 1, false, false);
        assertEquals(true, PixelTransfer.write(new float[] {5, 0, 0, 0, 0, 0, 0, 0}, GL11.GL_STENCIL_INDEX, GL11.GL_UNSIGNED_BYTE, 2, 1, store, out));
        assertEquals(0, out.get(4));
        assertEquals(13, out.get(5));
        assertEquals(3, out.get(6));
    }

    @Test
    void indicesAreLookedUpInTheMaps() {
        PixelTransfer.map(GL11.GL_PIXEL_MAP_I_TO_G, new float[] {0, 1});
        PixelTransfer.map(GL11.GL_PIXEL_MAP_I_TO_A, new float[] {1});
        assertArrayEquals(new float[] {0, 1, 0, 1, 0, 0, 0, 1}, PixelTransfer.read(bytes(3, 2), 2, 1, GL11.GL_COLOR_INDEX, GL11.GL_UNSIGNED_BYTE, STORE), 0);
        PixelTransfer.map(GL11.GL_PIXEL_MAP_I_TO_G, new float[] {0, 1, 0}); // three entries: refused
        assertEquals(2, PixelTransfer.map(GL11.GL_PIXEL_MAP_I_TO_G).length);
    }

    @Test
    void theRasterPositionIsAPointInTheWindowOrOutsideTheView() {
        Matrix4f screen = new Matrix4f().ortho(0, 100, 50, 0, -1, 1);
        float[] at = {0, 0, 0, 1};
        assertTrue(PixelDraws.place(screen, new int[] {0, 0, 200, 100}, new float[] {0, 1}, 25, 10, 0, 1, at));
        assertArrayEquals(new float[] {50, 80, 0.5F, 1}, at, 1e-4F);
        assertFalse(PixelDraws.place(screen, new int[] {0, 0, 200, 100}, new float[] {0, 1}, -1, 10, 0, 1, at));
    }
}
