package legacyconnector.v1_7_10.net.minecraftforge.client.model.obj;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * The faces of a group as they were drawn, to tell whether they still are the same. All of it is public and mods may move a corner between two
 * draws, so every value the draw reads is compared; that costs a fraction of writing the corners.
 */
final class ObjShape {
    private final Face[] faces;
    /** Per face: its arrays of corners, normals and texture coordinates (the last two may be null), and what each held. */
    private final Object[][] arrays, held;
    private final Vertex[] points;
    private final TextureCoordinate[] textures;
    private final Vertex[] faceNormals;
    private final float[] xyz, uv;

    private ObjShape(List<Face> list) {
        int n = list.size();
        faces = list.toArray(new Face[0]);
        arrays = new Object[n * 3][];
        held = new Object[n * 3][];
        faceNormals = new Vertex[n];
        Set<Vertex> points = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<TextureCoordinate> textures = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < n; i++) {
            Face f = faces[i];
            if (f.faceNormal == null) f.faceNormal = f.calculateFaceNormal();
            points.add(faceNormals[i] = f.faceNormal);
            keep(i * 3, f.vertices);
            keep(i * 3 + 1, f.vertexNormals);
            keep(i * 3 + 2, f.textureCoordinates);
            Collections.addAll(points, f.vertices);
            if (f.vertexNormals != null) Collections.addAll(points, f.vertexNormals);
            if (f.textureCoordinates != null) Collections.addAll(textures, f.textureCoordinates);
        }
        points.remove(null);
        textures.remove(null);
        this.points = points.toArray(new Vertex[0]);
        this.textures = textures.toArray(new TextureCoordinate[0]);
        xyz = new float[this.points.length * 3];
        uv = new float[this.textures.length * 2];
        int o = 0;
        for (Vertex v : this.points) {
            xyz[o++] = v.x;
            xyz[o++] = v.y;
            xyz[o++] = v.z;
        }
        o = 0;
        for (TextureCoordinate t : this.textures) {
            uv[o++] = t.u;
            uv[o++] = t.v;
        }
    }

    private void keep(int slot, Object[] array) {
        arrays[slot] = array;
        held[slot] = array == null ? null : array.clone();
    }

    /** Null when a mod's own kind of face is among them: what it draws is its own business. */
    static ObjShape of(ArrayList<Face> faces) {
        for (Face f : faces) if (f == null || f.getClass() != Face.class || f.vertices == null) return null;
        return new ObjShape(faces);
    }

    /** Draws without a change after which the faces are compared once a frame: a mod that moves corners does so from the start. */
    private static final int SETTLED = 1000;
    private int unchanged;
    private long frame = -1;

    /** {@code frame}: the number of the frame being drawn. */
    boolean same(ArrayList<Face> now, long frame) {
        if (unchanged >= SETTLED && frame == this.frame && now.size() == faces.length) return true;
        if (!same(now)) return false;
        unchanged++;
        this.frame = frame;
        return true;
    }

    boolean same(ArrayList<Face> now) {
        int n = faces.length;
        if (now.size() != n) return false;
        for (int i = 0; i < n; i++) {
            Face f = faces[i];
            if (now.get(i) != f || f.faceNormal != faceNormals[i] || f.vertices != arrays[i * 3] || f.vertexNormals != arrays[i * 3 + 1]
                    || f.textureCoordinates != arrays[i * 3 + 2]) return false;
        }
        for (int i = 0; i < arrays.length; i++) {
            Object[] a = arrays[i], b = held[i];
            if (a == null) continue;
            for (int k = 0; k < a.length; k++) if (a[k] != b[k]) return false;
        }
        for (int i = 0, o = 0; i < points.length; i++, o += 3) {
            Vertex v = points[i];
            if (v.x != xyz[o] || v.y != xyz[o + 1] || v.z != xyz[o + 2]) return false;
        }
        for (int i = 0, o = 0; i < textures.length; i++, o += 2) {
            TextureCoordinate t = textures[i];
            if (t.u != uv[o] || t.v != uv[o + 1]) return false;
        }
        return true;
    }
}
