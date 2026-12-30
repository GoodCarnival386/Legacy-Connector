package legacyconnector.v1_7_10.org.lwjgl.opengl;

/** Legacy {@code org.lwjgl.opengl.ARBWindowPos}: {@link GL14}'s under their extension names. */
public class ARBWindowPos extends org.lwjgl.opengl.ARBWindowPos {
    protected ARBWindowPos() {
    }

    public static void glWindowPos2fARB(float x, float y) {
        GL14.glWindowPos2f(x, y);
    }

    public static void glWindowPos2dARB(double x, double y) {
        GL14.glWindowPos2d(x, y);
    }

    public static void glWindowPos2iARB(int x, int y) {
        GL14.glWindowPos2i(x, y);
    }

    public static void glWindowPos2sARB(short x, short y) {
        GL14.glWindowPos2s(x, y);
    }

    public static void glWindowPos3fARB(float x, float y, float z) {
        GL14.glWindowPos3f(x, y, z);
    }

    public static void glWindowPos3dARB(double x, double y, double z) {
        GL14.glWindowPos3d(x, y, z);
    }

    public static void glWindowPos3iARB(int x, int y, int z) {
        GL14.glWindowPos3i(x, y, z);
    }

    public static void glWindowPos3sARB(short x, short y, short z) {
        GL14.glWindowPos3s(x, y, z);
    }
}
