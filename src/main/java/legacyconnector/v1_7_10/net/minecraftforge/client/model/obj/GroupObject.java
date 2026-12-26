package legacyconnector.v1_7_10.net.minecraftforge.client.model.obj;

import java.util.ArrayList;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;

public class GroupObject {
    public String name;
    public ArrayList<Face> faces = new ArrayList<>();
    public int glDrawingMode;

    public GroupObject() {
        this("");
    }

    public GroupObject(String name) {
        this(name, -1);
    }

    public GroupObject(String name, int glDrawingMode) {
        this.name = name;
        this.glDrawingMode = glDrawingMode;
    }

    public void render() {
        if (faces.isEmpty()) return;
        Tessellator tessellator = Tessellator.mcc$get$instance();
        if (getClass() == GroupObject.class && tessellator.mcc$mayKeep() && mcc$drawKept(tessellator)) return;
        tessellator.startDrawing(glDrawingMode);
        render(tessellator);
        tessellator.draw();
    }

    /** What the group drew last by itself, and the faces it drew. */
    private ObjShape mcc$shape;
    private org.kylebeep.legacyconnector.v1_7_10.client.LegacyVertices.Snapshot mcc$drawn;
    private int mcc$drawnMode;
    private org.kylebeep.legacyconnector.v1_7_10.client.KeptDraw mcc$kept;

    /**
     * Draws the group from what it drew before, as long as its faces are the same: a renderer draws its models every frame, for every block
     * and entity, and writing each corner again took most of the frame.
     */
    private boolean mcc$drawKept(Tessellator tessellator) {
        if (mcc$drawn == null || mcc$drawnMode != glDrawingMode || !mcc$shape.same(faces, org.kylebeep.legacyconnector.v1_7_10.client.KeptDraw.frame())) {
            mcc$drawn = null;
            ObjShape shape = ObjShape.of(faces);
            if (shape == null) return false;
            tessellator.startDrawing(glDrawingMode);
            render(tessellator);
            mcc$drawn = tessellator.mcc$take();
            mcc$drawnMode = glDrawingMode;
            mcc$shape = shape;
        }
        if (mcc$kept == null) mcc$kept = new org.kylebeep.legacyconnector.v1_7_10.client.KeptDraw();
        if (!mcc$kept.draw(mcc$drawn)) org.kylebeep.legacyconnector.v1_7_10.client.LegacyVertices.emit(mcc$drawn);
        return true;
    }

    public void render(Tessellator tessellator) {
        for (Face face : faces) face.addFaceForRender(tessellator);
    }
}
