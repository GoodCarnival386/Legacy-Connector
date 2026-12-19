package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.util.List;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.system.MemoryUtil;

/**
 * A legacy render type (fixed-function era) built with one vertex format around a setup that binds a shader of another: IE's shader layers,
 * {@code new RenderType(name, BLOCK, ...)} whose setup runs an entity type's. GL 1.x drew any format with any state (each array by its use);
 * a 1.21.1 core shader reads attributes by position in its own format ({@code VertexFormat.setupBufferState} binds element {@code i} to
 * location {@code i}), so a block-format mesh under the entity shader fed its lightmap coordinates to the overlay and its normals to the lightmap.
 * While such a type draws, a mesh of the type's format is copied into the shader's format before the upload: the shared elements as they are,
 * the others as GL's defaults for a missing array (no overlay, full-bright lightmap, white, up normal, texture coordinate 0); a shader pack's
 * extensions of the formats (Iris) carry their own elements across. Only when every element the shader reads is there or has such a default.
 * A copy into an entity format (the lit states) takes the lights a mod recoloured, as the lit state it stood for did in GL ({@link LightTint}). Armed by the legacy type from its setup to its clear. Render thread only.
 */
public final class FormatBridge {
    private FormatBridge() {}

    /** The elements a missing array has a GL default for (white, texture coordinate 0, no overlay, full-bright lightmap, up normal). */
    private static final List<VertexFormatElement> DEFAULTED = List.of(VertexFormatElement.COLOR, VertexFormatElement.UV0, VertexFormatElement.UV1,
            VertexFormatElement.UV2, VertexFormatElement.NORMAL);

    /** OverlayTexture.NO_OVERLAY (u 0, v 10) and LightTexture.FULL_BRIGHT (240, 240), as packed shorts. */
    static final int NO_OVERLAY = 10 << 16, FULL_BRIGHT = 240 | 240 << 16;

    private static VertexFormat armed;
    /** Holds converted copies until their upload (render thread; each result is freed by the upload). */
    private static ByteBufferBuilder converted;

    /** A legacy type that writes {@code format} sets up its draw. */
    public static void arm(VertexFormat format) {
        armed = format;
    }

    public static void disarm(VertexFormat format) {
        if (armed == format) armed = null;
    }

    /** The mesh in the bound shader's format when an armed legacy type's mesh differs from it, else {@code mesh}; a replaced mesh is closed. */
    public static MeshData prepare(MeshData mesh) {
        VertexFormat legacy = armed;
        if (legacy == null || mesh == null) return mesh;
        VertexFormat from = mesh.drawState().format();
        ShaderInstance shader = RenderSystem.getShader();
        if (shader == null || !carries(from, legacy)) return mesh;
        VertexFormat to = shader.getVertexFormat();
        if (to == null || to == from || !convertible(from, to)) return mesh;
        boolean sorted = mesh.indexBuffer() != null;
        if (sorted && mesh.drawState().mode() != VertexFormat.Mode.QUADS) return mesh;
        MeshData copy = convert(mesh, from, to);
        if (copy == null) return mesh;
        if (sorted) copy.sortQuads(converted, RenderSystem.getVertexSorting());
        mesh.close();
        if (to.contains(VertexFormatElement.UV1)) LightTint.apply(copy); // the entity formats (overlay): the lit states
        return copy;
    }

    /** The mesh is the legacy type's: its format, or a shader pack's extension of it (Iris adds its own elements to the formats). */
    static boolean carries(VertexFormat mesh, VertexFormat legacy) {
        if (mesh == legacy) return true;
        for (VertexFormatElement e : legacy.getElements()) if (!mesh.contains(e)) return false;
        return true;
    }

    /** Every element {@code to} reads is in {@code from} or has a GL default, positions included. */
    static boolean convertible(VertexFormat from, VertexFormat to) {
        if (!to.contains(VertexFormatElement.POSITION) || !from.contains(VertexFormatElement.POSITION)) return false;
        for (VertexFormatElement e : to.getElements()) if (!from.contains(e) && !DEFAULTED.contains(e)) return false;
        return true;
    }

    private static MeshData convert(MeshData mesh, VertexFormat from, VertexFormat to) {
        MeshData.DrawState state = mesh.drawState();
        int n = state.vertexCount(), fromStride = from.getVertexSize(), toStride = to.getVertexSize();
        if (converted == null) converted = new ByteBufferBuilder(Math.max(256, n * toStride));
        long dst = converted.reserve(n * toStride);
        long src = MemoryUtil.memAddress(mesh.vertexBuffer());
        for (int i = 0; i < n; i++) copyVertex(src + (long) i * fromStride, from, dst + (long) i * toStride, to);
        ByteBufferBuilder.Result result = converted.build();
        if (result == null) return null;
        return new MeshData(result, new MeshData.DrawState(to, n, state.indexCount(), state.mode(), state.indexType()));
    }

    /** One vertex of {@code from} at {@code s} written as {@code to} at {@code d}: shared elements copied, missing ones GL's defaults. */
    static void copyVertex(long s, VertexFormat from, long d, VertexFormat to) {
        MemoryUtil.memSet(d, 0, to.getVertexSize());
        for (VertexFormatElement e : to.getElements()) {
            long at = d + to.getOffset(e);
            if (from.contains(e)) {
                MemoryUtil.memCopy(s + from.getOffset(e), at, e.byteSize());
            } else if (e == VertexFormatElement.COLOR) {
                MemoryUtil.memPutInt(at, 0xFFFFFFFF);
            } else if (e == VertexFormatElement.UV1) {
                MemoryUtil.memPutInt(at, NO_OVERLAY);
            } else if (e == VertexFormatElement.UV2) {
                MemoryUtil.memPutInt(at, FULL_BRIGHT);
            } else if (e == VertexFormatElement.NORMAL) {
                MemoryUtil.memPutByte(at + 1, (byte) 127);
            }
        }
    }
}
