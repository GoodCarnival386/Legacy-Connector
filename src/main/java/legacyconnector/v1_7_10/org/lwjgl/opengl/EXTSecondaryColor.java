package legacyconnector.v1_7_10.org.lwjgl.opengl;

/** Legacy {@code org.lwjgl.opengl.EXTSecondaryColor}: {@link GL14}'s under their extension names. */
public class EXTSecondaryColor extends org.lwjgl.opengl.EXTSecondaryColor {
    protected EXTSecondaryColor() {
    }

    public static void glSecondaryColor3bEXT(byte r, byte g, byte b) {
        GL14.glSecondaryColor3b(r, g, b);
    }

    public static void glSecondaryColor3fEXT(float r, float g, float b) {
        GL14.glSecondaryColor3f(r, g, b);
    }

    public static void glSecondaryColor3dEXT(double r, double g, double b) {
        GL14.glSecondaryColor3d(r, g, b);
    }

    public static void glSecondaryColor3ubEXT(byte r, byte g, byte b) {
        GL14.glSecondaryColor3ub(r, g, b);
    }

    public static void glSecondaryColorPointerEXT(int size, int stride, java.nio.DoubleBuffer data) {
        GL14.glSecondaryColorPointer(size, stride, data);
    }

    public static void glSecondaryColorPointerEXT(int size, int stride, java.nio.FloatBuffer data) {
        GL14.glSecondaryColorPointer(size, stride, data);
    }

    public static void glSecondaryColorPointerEXT(int size, boolean unsigned, int stride, java.nio.ByteBuffer data) {
        GL14.glSecondaryColorPointer(size, unsigned, stride, data);
    }

    public static void glSecondaryColorPointerEXT(int size, int type, int stride, long offset) {
        GL14.glSecondaryColorPointer(size, type, stride, offset);
    }
}
