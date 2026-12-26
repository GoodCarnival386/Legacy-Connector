package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;

/**
 * The colour of a tinted corner under GL lighting. The old lights are an ambient light of 0.4 and two lamps of 0.6: on a face turned up they add up to
 * 1.37, and GL cut the light off at 1 only after it had multiplied it with the colour, so a tinted face came out up to that much brighter than its tint
 * (grass that a track lays under its rails was lighter than the grass beside it). The modern shader cuts the light off first. What it leaves out goes into
 * the colour. A white face is the same either way.
 */
final class LitTint {
    private static final float AMBIENT = 0.4F, LAMP = 0.6F;

    private LitTint() {}

    static boolean tinted(int argb) {
        return (argb & 0xFFFFFF) != 0xFFFFFF;
    }

    /** What the old lights add up to on a face with this normal (any length). */
    static float light(float nx, float ny, float nz, Vector3f[] lights) {
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1.0E-6F) return 1.0F;
        return AMBIENT + LAMP * (Math.max(0.0F, lights[0].dot(nx, ny, nz)) + Math.max(0.0F, lights[1].dot(nx, ny, nz))) / length;
    }

    static int apply(int argb, float nx, float ny, float nz, Vector3f[] lights) {
        float light = light(nx, ny, nz, lights);
        if (light <= 1.0F) return argb;
        return argb & 0xFF000000 | part(argb >> 16 & 0xFF, light) << 16 | part(argb >> 8 & 0xFF, light) << 8 | part(argb & 0xFF, light);
    }

    private static int part(int value, float light) {
        return Math.min(255, Math.round(value * light));
    }

    /** Model boxes in a colour: their corners come whole, with the normal already turned. */
    static final class Consumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final Vector3f[] lights;

        Consumer(VertexConsumer delegate, Vector3f[] lights) {
            this.delegate = delegate;
            this.lights = lights;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            delegate.addVertex(x, y, z, tinted(color) ? apply(color, nx, ny, nz, lights) : color, u, v, overlay, light, nx, ny, nz);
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
            delegate.setNormal(x, y, z);
            return this;
        }
    }
}
