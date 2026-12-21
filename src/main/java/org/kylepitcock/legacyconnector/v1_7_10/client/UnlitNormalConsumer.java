package org.kylepitcock.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Model boxes drawn while legacy code has {@code GL_LIGHTING} off in the world: every vertex gets the normal raw geometry gets in that state
 * (see {@code RenderContext} vertex emission), which takes the full diffuse light, instead of the box's face normal. GL drew such boxes
 * unshaded; with their face normals the entity shader dimmed the sides turned away from its lights (Advanced Lightsabers' blade core, drawn
 * white with lighting off, showed a grey side).
 */
final class UnlitNormalConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final float nx, ny, nz;

    UnlitNormalConsumer(VertexConsumer delegate, float[] normal) {
        this.delegate = delegate;
        this.nx = normal[0];
        this.ny = normal[1];
        this.nz = normal[2];
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        delegate.setColor(r, g, b, a);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        delegate.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(nx, ny, nz);
        return this;
    }
}
