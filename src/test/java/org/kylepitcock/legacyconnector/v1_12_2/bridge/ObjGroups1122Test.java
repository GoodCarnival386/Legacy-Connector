package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Optional;
import javax.vecmath.Vector4f;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.obj.OBJModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The groups of an OBJ model: the faces handed out are copies. */
class ObjGroups1122Test {
    @BeforeAll
    static void boot() {
        org.kylepitcock.legacyconnector.GameForTests.boot();
    }

    private static OBJModel.Group group(String name, OBJModel.Material material, float z) {
        OBJModel.Vertex[] v = {new OBJModel.Vertex(new Vector4f(0, 0, z, 1), material), new OBJModel.Vertex(new Vector4f(1, 0, z, 1), material),
                new OBJModel.Vertex(new Vector4f(1, 1, z, 1), material), new OBJModel.Vertex(new Vector4f(0, 1, z, 1), material)};
        OBJModel.Group group = new OBJModel.Group(name);
        group.getFaces().add(new OBJModel.Face(v));
        return group;
    }

    @Test
    void theFacesAreCopiesWithoutATransformToo() {
        OBJModel.Material material = new OBJModel.Material();
        OBJModel.Group group = group("a", material, 0.5F);
        OBJModel.Face own = group.getFaces().iterator().next();
        var out = group.applyTransform(Optional.empty());
        assertEquals(1, out.size());
        OBJModel.Face copy = out.iterator().next();
        assertNotSame(own, copy);
        for (int i = 0; i < 4; i++) assertEquals(own.getVertices()[i].getPos(), copy.getVertices()[i].getPos());
        copy.getVertices()[0].setMaterial(new OBJModel.Material());
        assertSame(material, own.getVertices()[0].getMaterial(), "a caller may colour what it was given");
    }
}
