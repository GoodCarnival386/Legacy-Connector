package legacyconnector.v1_7_10.net.minecraftforge.client.model.obj;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

/** A model's group is drawn from what it drew before only while every value its faces are drawn from is the same. */
class ObjShapeTest {
    private static ArrayList<Face> faces() {
        String obj = """
                v 0 0 0
                v 1 0 0
                v 1 1 0
                v 0 1 0
                vt 0 0
                vt 1 0
                vt 1 1
                vt 0 1
                vn 0 0 1
                g a
                f 1/1/1 2/2/1 3/3/1
                f 1/1/1 3/3/1 4/4/1
                """;
        return new WavefrontObject("test", new ByteArrayInputStream(obj.getBytes(StandardCharsets.UTF_8))).groupObjects.get(0).faces;
    }

    private static void seen(java.util.function.Consumer<ArrayList<Face>> change) {
        ArrayList<Face> faces = faces();
        ObjShape shape = ObjShape.of(faces);
        assertTrue(shape.same(faces));
        change.accept(faces);
        assertFalse(shape.same(faces));
    }

    @Test
    void everyChangeOfAFaceIsSeen() {
        seen(f -> f.get(1).vertices[2].y = 2);
        seen(f -> f.get(0).vertices[1] = new Vertex(1, 0, 0));
        seen(f -> f.get(0).vertices = f.get(0).vertices.clone());
        seen(f -> f.get(0).vertexNormals[0].z = -1);
        seen(f -> f.get(0).vertexNormals = null);
        seen(f -> f.get(1).textureCoordinates[0].u = 0.5F);
        seen(f -> f.get(1).textureCoordinates = null);
        seen(f -> f.get(1).faceNormal = new Vertex(0, 1, 0));
        seen(f -> f.remove(1));
        seen(f -> f.add(new Face()));
        seen(f -> f.add(f.remove(0)));
    }

    @Test
    void aModelThatStayedTheSameIsComparedAgainInTheNextFrame() {
        ArrayList<Face> faces = faces();
        ObjShape shape = ObjShape.of(faces);
        for (int i = 0; i < 5000; i++) assertTrue(shape.same(faces, i / 100));
        faces.get(0).vertices[0].x = 3;
        assertFalse(shape.same(faces, 50));
    }

    @Test
    void aModsOwnFaceIsNotKept() {
        ArrayList<Face> faces = faces();
        faces.add(new Face() {});
        assertNull(ObjShape.of(faces));
    }
}
