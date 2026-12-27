package legacyconnector.v1_12_2.org.lwjgl.opengl;

/**
 * Legacy {@code org.lwjgl.opengl.GL15} for 1.12.2 mods: the 1.7.10 shim's buffer objects (emulated for fixed-function arrays), and LWJGL 2's names
 * of the queries.
 */
public class GL15 extends legacyconnector.v1_7_10.org.lwjgl.opengl.GL15 {
    protected GL15() {
    }

    public static int glGenQueries() {
        return org.lwjgl.opengl.GL15.glGenQueries();
    }

    /** LWJGL 2's name for {@code glGetQueryObjectiv}. */
    public static void glGetQueryObject(int id, int pname, java.nio.IntBuffer params) {
        org.lwjgl.opengl.GL15.glGetQueryObjectiv(id, pname, params);
    }

    /** LWJGL 2's name for {@code glGetQueryObjectuiv}. */
    public static void glGetQueryObjectu(int id, int pname, java.nio.IntBuffer params) {
        org.lwjgl.opengl.GL15.glGetQueryObjectuiv(id, pname, params);
    }

    public static void glDeleteQueries(int id) {
        org.lwjgl.opengl.GL15.glDeleteQueries(id);
    }
}
