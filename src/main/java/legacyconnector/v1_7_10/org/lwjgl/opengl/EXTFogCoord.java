package legacyconnector.v1_7_10.org.lwjgl.opengl;

/** Legacy {@code org.lwjgl.opengl.EXTFogCoord} (not in LWJGL 3): {@link GL14}'s under their extension names. */
public class EXTFogCoord {
    protected EXTFogCoord() {
    }

    public static final int GL_FOG_COORDINATE_SOURCE_EXT = 0x8450;
    public static final int GL_FOG_COORDINATE_EXT = 0x8451;
    public static final int GL_FRAGMENT_DEPTH_EXT = 0x8452;
    public static final int GL_CURRENT_FOG_COORDINATE_EXT = 0x8453;
    public static final int GL_FOG_COORDINATE_ARRAY_TYPE_EXT = 0x8454;
    public static final int GL_FOG_COORDINATE_ARRAY_STRIDE_EXT = 0x8455;
    public static final int GL_FOG_COORDINATE_ARRAY_POINTER_EXT = 0x8456;
    public static final int GL_FOG_COORDINATE_ARRAY_EXT = 0x8457;

    public static void glFogCoordfEXT(float coord) {
        GL14.glFogCoordf(coord);
    }

    public static void glFogCoorddEXT(double coord) {
        GL14.glFogCoordd(coord);
    }

    public static void glFogCoordPointerEXT(int stride, java.nio.DoubleBuffer data) {
        GL14.glFogCoordPointer(stride, data);
    }

    public static void glFogCoordPointerEXT(int stride, java.nio.FloatBuffer data) {
        GL14.glFogCoordPointer(stride, data);
    }

    public static void glFogCoordPointerEXT(int type, int stride, long offset) {
        GL14.glFogCoordPointer(type, stride, offset);
    }
}
