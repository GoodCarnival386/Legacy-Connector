package legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.Test;

/** Quads built element by element share their equal rows; what a consumer does to the numbers it gets stays its own business. */
class UnpackedQuadRowsTest {
    private static final VertexFormat FORMAT = DefaultVertexFormats.ITEM;

    private static UnpackedBakedQuad quad(float shift) {
        var b = new UnpackedBakedQuad.Builder(FORMAT);
        for (int v = 0; v < 4; v++) for (int e = 0; e < FORMAT.getElementCount(); e++) b.put(e, e == 0 ? v + shift : 0.5F, 0.25F, 1.0F, 1.0F);
        return b.build();
    }

    /** Collects what a quad hands out, then writes into it. */
    private static final class Greedy implements IVertexConsumer {
        final StringBuilder seen = new StringBuilder();

        @Override public VertexFormat getVertexFormat() { return FORMAT; }
        @Override public void setQuadTint(int tint) {}
        @Override public void setQuadOrientation(EnumFacing orientation) {}
        @Override public void setApplyDiffuseLighting(boolean diffuse) {}
        @Override public void setTexture(TextureAtlasSprite texture) {}

        @Override public void put(int element, float... data) {
            seen.append(element).append(java.util.Arrays.toString(data));
            java.util.Arrays.fill(data, 99);
        }
    }

    private static String piped(UnpackedBakedQuad quad) {
        Greedy g = new Greedy();
        quad.pipe(g);
        return g.seen.toString();
    }

    @Test
    void equalRowsAreOneArray() {
        UnpackedBakedQuad a = quad(0), b = quad(7);
        assertSame(a.unpackedData[0][1], a.unpackedData[3][1]);
        assertSame(a.unpackedData[0][1], b.unpackedData[2][1]);
        assertNotEquals(a.unpackedData[0][0][0], b.unpackedData[0][0][0]);
        assertArrayEquals(new float[] {2, 0.25F, 1, 1}, a.unpackedData[2][0]);
    }

    @Test
    void aConsumerThatWritesIntoItsNumbersChangesNoQuad() {
        UnpackedBakedQuad a = quad(0), b = quad(0);
        String first = piped(a);
        assertFalse(first.contains("99"));
        assertEquals(first, piped(a));
        assertEquals(first, piped(b));
        assertArrayEquals(b.getVertexData(), a.getVertexData());
    }
}
