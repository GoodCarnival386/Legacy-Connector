package legacyconnector.v1_7_10.org.lwjgl.opengl;

/** Legacy {@code org.lwjgl.opengl.EXTCompiledVertexArray}: a promise not to change the arrays while they are locked, which the emulated ones have no use for. */
public class EXTCompiledVertexArray extends org.lwjgl.opengl.EXTCompiledVertexArray {
    protected EXTCompiledVertexArray() {
    }

    public static void glLockArraysEXT(int first, int count) {
        // only a hint
    }

    public static void glUnlockArraysEXT() {
        // only a hint
    }
}
