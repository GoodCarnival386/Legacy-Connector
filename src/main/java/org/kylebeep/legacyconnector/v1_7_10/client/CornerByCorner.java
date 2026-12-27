package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashSet;
import java.util.Set;

/**
 * Keeps the boxes of a legacy model on the game's own way of computing them. A renderer mod may give the buffers an interface of its own and write a box
 * straight into them: Sodium turns one corner and adds the turned edges to it, where the game turns each corner, and the two differ in the last bits. Our
 * own buffers (tint, unlit normals, a texture matrix) have no such interface, so a model drawn twice in the same place, once through one of them (a dyed
 * layer and its white overlay, a lit model and its unlit glow), lay at two depths and flickered in stripes. Behind this one every layer is computed alike.
 * It costs the renderer mod's speed, so only parts with such a layer on them go this way ({@link PartLayers}).
 */
final class CornerByCorner implements VertexConsumer {
    private static final Set<Class<?>> PLAIN = new HashSet<>();

    static {
        collect(VertexConsumer.class, PLAIN);
    }

    /** Whether a class of buffers has an interface the game's buffers do not have. */
    private static final ClassValue<Boolean> OWN_WAY = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            Set<Class<?>> all = new HashSet<>();
            for (Class<?> c = type; c != null; c = c.getSuperclass()) for (Class<?> i : c.getInterfaces()) collect(i, all);
            return !PLAIN.containsAll(all);
        }
    };

    private final VertexConsumer delegate;

    private CornerByCorner(VertexConsumer delegate) {
        this.delegate = delegate;
    }

    /** The buffer itself where nobody writes boxes in another way. */
    static VertexConsumer of(VertexConsumer buffer) {
        return hasOwnWay(buffer) ? new CornerByCorner(buffer) : buffer;
    }

    /** Whether a renderer mod may write boxes into the buffer in a way of its own. */
    static boolean hasOwnWay(VertexConsumer buffer) {
        return OWN_WAY.get(buffer.getClass());
    }

    private static void collect(Class<?> type, Set<Class<?>> into) {
        if (into.add(type)) for (Class<?> i : type.getInterfaces()) collect(i, into);
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        delegate.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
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
