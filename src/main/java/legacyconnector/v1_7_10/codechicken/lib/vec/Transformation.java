package legacyconnector.v1_7_10.codechicken.lib.vec;

import legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState;

/**
 * CodeChickenLib's geometric transformation of Vector3s; subclasses implement the vector and matrix forms. In a render pipeline it moves the vertices (and
 * turns their normals): {@code model.render(translation, icon)}.
 */
public abstract class Transformation extends ITransformation<Vector3, Transformation> implements CCRenderState.IVertexOperation {
    public static final int operationIndex = CCRenderState.registerOperation();

    /** Transforms a normal (direction): the translation part is ignored. */
    public void applyN(Vector3 normal) {
        apply(normal);
    }

    /** Multiplies the matrix by this transformation. */
    public abstract void apply(Matrix4 mat);

    public Transformation at(Vector3 point) {
        return new TransformationList(new Translation(-point.x, -point.y, -point.z), this, point.translation());
    }

    public TransformationList with(Transformation t) {
        return new TransformationList(this, t);
    }

    public Transformation merge(Transformation next) {
        return null;
    }

    /** Applies the transformation to the current OpenGL matrix. */
    public void glApply() {
        Matrix4 m = new Matrix4();
        apply(m);
        m.glApply();
    }

    @Override
    public boolean load() {
        CCRenderState.pipeline.addRequirement(CCRenderState.normalAttrib.operationID());
        return !isRedundant();
    }

    @Override
    public void operate() {
        apply(CCRenderState.vert.vec);
        if (CCRenderState.normalAttrib.active) applyN(CCRenderState.normal);
    }

    @Override
    public int operationID() {
        return operationIndex;
    }
}
