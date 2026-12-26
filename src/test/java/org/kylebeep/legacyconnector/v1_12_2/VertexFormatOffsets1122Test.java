package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import org.junit.jupiter.api.Test;

/** The byte offset of each attribute in a vertex, which the buffer builder asks for with every attribute it writes. */
class VertexFormatOffsets1122Test {
    @Test
    void offsetsFollowTheElements() {
        VertexFormat f = new VertexFormat().addElement(DefaultVertexFormats.POSITION_3F);
        for (int i = 0; i < 10; i++) f.addElement(DefaultVertexFormats.COLOR_4UB);
        assertEquals(0, f.getOffset(0));
        for (int i = 1; i <= 10; i++) assertEquals(12 + 4 * (i - 1), f.getOffset(i));
        assertThrows(IndexOutOfBoundsException.class, () -> f.getOffset(11));
        f.clear();
        assertThrows(IndexOutOfBoundsException.class, () -> f.getOffset(0));
        assertEquals(12, f.addElement(DefaultVertexFormats.POSITION_3F).addElement(DefaultVertexFormats.TEX_2F).getOffset(1));
        assertEquals(12, new VertexFormat(f).getOffset(1));
    }
}
