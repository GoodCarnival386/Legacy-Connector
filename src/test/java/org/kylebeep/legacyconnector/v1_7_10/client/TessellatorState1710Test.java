package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import org.junit.jupiter.api.Test;

/** The Tessellator's private state, as mods read it by reflection (the names and values of 1.7.10's class). */
class TessellatorState1710Test {
    private static String state(Tessellator t) throws ReflectiveOperationException {
        StringBuilder s = new StringBuilder();
        for (String name : new String[] {"vertexCount", "drawMode", "hasTexture", "hasBrightness", "hasColor", "hasNormals", "isColorDisabled"}) {
            Object v = Tessellator.class.getField(name).get(t);
            s.append(v instanceof Boolean b ? b ? "1" : "0" : v + " ");
        }
        return s.toString();
    }

    private static void quad(Tessellator t) {
        for (int i = 0; i < 4; i++) t.addVertex(i, 0, 0);
    }

    @Test
    void aDrawIsCountedAndMarked() throws Exception {
        var t = new Tessellator();
        t.startDrawingQuads();
        assertEquals("0 7 00000", state(t));
        t.setBrightness(240);
        t.setColorOpaque_F(1, 1, 1);
        quad(t);
        assertEquals("4 7 01100", state(t));
        t.setNormal(0, 1, 0);
        t.addVertexWithUV(0, 0, 0, 0.25, 0.5);
        t.disableColor();
        assertEquals("5 7 11111", state(t));
        assertEquals(127 << 8, Tessellator.class.getField("normal").getInt(t));
        assertEquals(0.5, Tessellator.class.getField("textureV").getDouble(t));
        assertEquals(5, t.mcc$take().vertices().size());
        assertEquals("0 7 11111", state(t), "the marks stay until the next draw begins");
        t.startDrawing(4);
        assertEquals("0 4 00000", state(t));
    }

    @Test
    void theModeCountsWhenTheDrawEnds() throws Exception {
        var t = new Tessellator();
        t.startDrawingQuads();
        quad(t);
        Tessellator.class.getField("drawMode").setInt(t, LegacyVertices.GL_LINES);
        assertEquals(LegacyVertices.GL_LINES, t.mcc$take().mode());
    }

    @Test
    void aDrawTheModEndedItselfLeavesNothing() throws Exception {
        var t = new Tessellator();
        t.startDrawingQuads();
        quad(t);
        t.isDrawing = false;
        t.reset();
        assertEquals("0 7 00000", state(t));
        assertEquals(0, Tessellator.mcc$get$rawBufferIndex(t));
    }

    @Test
    void aDisabledColourKeepsTheOneBefore() throws Exception {
        var t = new Tessellator();
        t.startDrawingQuads();
        t.setColorRGBA(1, 2, 3, 4);
        t.disableColor();
        t.setColorRGBA(5, 6, 7, 8);
        assertEquals(4 << 24 | 3 << 16 | 2 << 8 | 1, t.color);
    }

    @Test
    void aSavedStateBringsItsMarks() throws Exception {
        var t = new Tessellator();
        t.startDrawingQuads();
        t.setVertexState(new legacyconnector.v1_7_10.net.minecraft.client.shader.TesselatorVertexState(new int[32], 32, 4, true, false, true, false));
        assertEquals("4 7 10010", state(t));
    }

    @Test
    void whatAModWritesIntoTheFieldsCountsLikeTheSetters() {
        Tessellator set = new Tessellator(), written = new Tessellator();
        set.startDrawingQuads();
        written.startDrawingQuads();
        set.setColorRGBA(10, 20, 30, 40);
        written.hasColor = true;
        written.color = 40 << 24 | 30 << 16 | 20 << 8 | 10;
        quad(set);
        quad(written);
        set.setColorRGBA(50, 60, 70, 80);
        written.color = 80 << 24 | 70 << 16 | 60 << 8 | 50;
        quad(set);
        quad(written);
        var a = set.mcc$take().vertices();
        var b = written.mcc$take().vertices();
        assertEquals(8, b.size());
        for (int i = 0; i < 8; i++) assertArrayEquals(a.get(i), b.get(i), "vertex " + i);
    }
}
