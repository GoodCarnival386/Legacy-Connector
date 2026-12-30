package legacyconnector.v1_7_10.org.lwjgl.opengl;

/** Legacy {@code org.lwjgl.opengl.ARBMultitexture}: the texture units of {@link GL13} under their extension names (the driver has these calls no more). */
public class ARBMultitexture extends org.lwjgl.opengl.ARBMultitexture {
    protected ARBMultitexture() {
    }

    public static void glActiveTextureARB(int unit) {
        GL13.glActiveTexture(unit);
    }

    public static void glClientActiveTextureARB(int unit) {
        GL13.glClientActiveTexture(unit);
    }

    public static void glMultiTexCoord1fARB(int unit, float s) {
        GL13.glMultiTexCoord1f(unit, s);
    }

    public static void glMultiTexCoord1dARB(int unit, double s) {
        GL13.glMultiTexCoord1d(unit, s);
    }

    public static void glMultiTexCoord1iARB(int unit, int s) {
        GL13.glMultiTexCoord1i(unit, s);
    }

    public static void glMultiTexCoord1sARB(int unit, short s) {
        GL13.glMultiTexCoord1s(unit, s);
    }

    public static void glMultiTexCoord2fARB(int unit, float s, float t) {
        GL13.glMultiTexCoord2f(unit, s, t);
    }

    public static void glMultiTexCoord2dARB(int unit, double s, double t) {
        GL13.glMultiTexCoord2d(unit, s, t);
    }

    public static void glMultiTexCoord2iARB(int unit, int s, int t) {
        GL13.glMultiTexCoord2i(unit, s, t);
    }

    public static void glMultiTexCoord2sARB(int unit, short s, short t) {
        GL13.glMultiTexCoord2s(unit, s, t);
    }

    public static void glMultiTexCoord3fARB(int unit, float s, float t, float r) {
        GL13.glMultiTexCoord3f(unit, s, t, r);
    }

    public static void glMultiTexCoord3dARB(int unit, double s, double t, double r) {
        GL13.glMultiTexCoord3d(unit, s, t, r);
    }

    public static void glMultiTexCoord3iARB(int unit, int s, int t, int r) {
        GL13.glMultiTexCoord3i(unit, s, t, r);
    }

    public static void glMultiTexCoord3sARB(int unit, short s, short t, short r) {
        GL13.glMultiTexCoord3s(unit, s, t, r);
    }

    public static void glMultiTexCoord4fARB(int unit, float s, float t, float r, float q) {
        GL13.glMultiTexCoord4f(unit, s, t, r, q);
    }

    public static void glMultiTexCoord4dARB(int unit, double s, double t, double r, double q) {
        GL13.glMultiTexCoord4d(unit, s, t, r, q);
    }

    public static void glMultiTexCoord4iARB(int unit, int s, int t, int r, int q) {
        GL13.glMultiTexCoord4i(unit, s, t, r, q);
    }

    public static void glMultiTexCoord4sARB(int unit, short s, short t, short r, short q) {
        GL13.glMultiTexCoord4s(unit, s, t, r, q);
    }
}
