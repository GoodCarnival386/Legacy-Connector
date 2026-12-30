package legacyconnector.v1_7_10.org.lwjgl.opengl;

/** Legacy {@code org.lwjgl.opengl.ARBTransposeMatrix} (not in LWJGL 3): {@link GL13}'s under their extension names. */
public class ARBTransposeMatrix {
    protected ARBTransposeMatrix() {
    }

    public static final int GL_TRANSPOSE_MODELVIEW_MATRIX_ARB = 0x84E3;
    public static final int GL_TRANSPOSE_PROJECTION_MATRIX_ARB = 0x84E4;
    public static final int GL_TRANSPOSE_TEXTURE_MATRIX_ARB = 0x84E5;
    public static final int GL_TRANSPOSE_COLOR_MATRIX_ARB = 0x84E6;

    public static void glLoadTransposeMatrixARB(java.nio.FloatBuffer matrix) {
        GL13.glLoadTransposeMatrix(matrix);
    }

    public static void glMultTransposeMatrixARB(java.nio.FloatBuffer matrix) {
        GL13.glMultTransposeMatrix(matrix);
    }
}
