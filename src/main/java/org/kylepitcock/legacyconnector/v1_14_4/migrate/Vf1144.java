package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

/**
 * 1.14 vertex formats 1.15 removed, and 1.14's index-based {@code VertexFormat} queries ({@code getOffset(int)} and {@code getIntegerSize} have 1.20.1 rows already) (forward/1.14.4/mc-fields.tsv, mc-calls.tsv). A removed format becomes
 * the 1.21.1 format with the same elements, or, where there is none, the largest one whose elements the 1.14 code still writes (1.21.1's buffer drops a write
 * for an element its format lacks, but throws for an element the format has and the vertex never got).
 */
public final class Vf1144 {
    private Vf1144() {}

    /** {@code BLOCK_NORMALS} (Forge's ITEM: position, colour, uv, normal). */
    public static VertexFormat blockNormals() {
        return DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL;
    }

    /** {@code ENTITY} (position, uv, normal): the normal is dropped. */
    public static VertexFormat entity() {
        return DefaultVertexFormat.POSITION_TEX;
    }

    /** {@code POSITION_TEX_NORMAL}: the normal is dropped. */
    public static VertexFormat positionTexNormal() {
        return DefaultVertexFormat.POSITION_TEX;
    }

    /** {@code POSITION_TEX2_COLOR} (position, uv, lightmap, colour). */
    public static VertexFormat positionTex2Color() {
        return DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR;
    }

    /** {@code POSITION_NORMAL}: the normal is dropped. */
    public static VertexFormat positionNormal() {
        return DefaultVertexFormat.POSITION;
    }

    public static int getElementCount(VertexFormat format) {
        return format.getElements().size();
    }

    public static VertexFormatElement getElement(VertexFormat format, int index) {
        return format.getElements().get(index);
    }

    public static boolean hasUv(VertexFormat format, int index) {
        return format.hasUV(index);
    }
}
