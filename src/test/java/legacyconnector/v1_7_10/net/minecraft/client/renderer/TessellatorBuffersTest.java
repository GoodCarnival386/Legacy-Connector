package legacyconnector.v1_7_10.net.minecraft.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import org.junit.jupiter.api.Test;

/** Forge 1.7.10 made the Tessellator's buffers static and shared; GTNHLib's manager of Tessellators reads the byte buffer's capacity when it starts. */
class TessellatorBuffersTest {
    private static Object read(String field) throws Exception {
        var getter = Tessellator.class.getMethod("mcc$get$" + field);
        assertTrue(Modifier.isStatic(getter.getModifiers()));
        return getter.invoke(null);
    }

    @Test
    void theSharedBufferHasForgesSizeAndTheViewsShareIt() throws Exception {
        ByteBuffer bytes = (ByteBuffer) read("byteBuffer");
        assertEquals(0x800000, bytes.capacity());
        assertTrue(bytes.isDirect());
        ((FloatBuffer) read("floatBuffer")).put(3, 1.5F);
        assertEquals(1.5F, bytes.getFloat(12));
        assertEquals(Float.floatToRawIntBits(1.5F), ((java.nio.IntBuffer) read("intBuffer")).get(3));
        assertEquals(0x400000, ((java.nio.ShortBuffer) read("shortBuffer")).capacity());
    }
}
