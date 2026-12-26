package org.kylebeep.legacyconnector.v1_12_2.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.kylebeep.legacyconnector.v1_7_10.client.KeptDraw;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyVertices;

/**
 * The meshes of 1.12.2's fancy clouds, kept between frames. They only change when the camera or the drift comes into another cloud texel (standing still:
 * every twenty seconds) or the clouds' colour changes by a step; in between they are moved by the matrix and drawn from the graphics card ({@link KeptDraw}).
 */
public final class KeptClouds1122 {
    private KeptClouds1122() {}

    /** Off: the clouds are made anew for every draw (a test compares the two). */
    public static volatile boolean on = true;

    /** What a mesh is made of; {@code light} and {@code dark}: its colours as they are written into the vertices. */
    record Key(int texelX, int texelZ, boolean undersides, boolean tops, long light, long dark) {
        static Key of(CloudMesh1122.Place at, float r, float g, float b) {
            return new Key(at.texelX(), at.texelZ(), at.undersides(), at.tops(), (long) rgb(r, g, b, 1.0F) << 32 | rgb(r, g, b, 0.9F),
                    (long) rgb(r, g, b, 0.8F) << 32 | rgb(r, g, b, 0.7F));
        }

        private static int rgb(float r, float g, float b, float shade) {
            return step(r * shade) << 16 | step(g * shade) << 8 | step(b * shade);
        }
    }

    /** A colour part as a vertex holds it. */
    private static int step(float part) {
        return (int) (part * 255.0F) & 255;
    }

    /** One more than a mod's sky needs at once: clouds seen from several heights in a frame, each in its colour. */
    static final int MAX = 8;

    /** The last {@link #MAX} meshes; one is made only when its key comes a second time, so clouds that differ in every draw are never kept. */
    static final class Meshes<M> {
        private final Consumer<M> gone;
        private final Map<Key, M> meshes = new LinkedHashMap<>(16, 0.75F, true);

        Meshes(Consumer<M> gone) {
            this.gone = gone;
        }

        M get(Key key, java.util.function.Supplier<M> make) {
            if (!meshes.containsKey(key)) {
                meshes.put(key, null);
                if (meshes.size() > MAX) {
                    var eldest = meshes.entrySet().iterator();
                    M old = eldest.next().getValue();
                    eldest.remove();
                    if (old != null) gone.accept(old);
                }
                return null;
            }
            M mesh = meshes.get(key);
            if (mesh == null) meshes.put(key, mesh = make.get());
            return mesh;
        }
    }

    /** A mesh for the draws of one call. */
    public static final class Mesh {
        private final LegacyVertices.Snapshot corners;
        private final KeptDraw kept = new KeptDraw();

        private Mesh(LegacyVertices.Snapshot corners) {
            this.corners = corners;
        }

        /**
         * Draws it. {@code written}: the pass before this one was written out, and so is this one: the depths of the two have to be equal to the last bit.
         * Returns whether it was written out.
         */
        public boolean draw(boolean written) {
            if (!written && kept.draw(corners)) return false;
            LegacyVertices.emit(corners);
            return true;
        }
    }

    private static final Meshes<Mesh> MESHES = new Meshes<>(mesh -> mesh.kept.release());

    /** The mesh of the clouds at a place, for the render thread; null when they have to be written out. */
    public static Mesh get(CloudMesh1122.Place at, float r, float g, float b, float alpha) {
        if (!on || org.kylebeep.legacyconnector.v1_7_10.client.DisplayLists.recording()) return null;
        return MESHES.get(Key.of(at, r, g, b), () -> {
            LegacyVertices out = new LegacyVertices();
            int a = step(alpha);
            out.begin(7);
            CloudMesh1122.still((x, y, z, u, v, cr, cg, cb) -> {
                out.uv(u, v);
                out.color(step(cr), step(cg), step(cb), a);
                out.vertex(x, y, z);
            }, at, r, g, b);
            return new Mesh(out.take());
        });
    }
}
