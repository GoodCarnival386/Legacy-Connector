package org.kylepitcock.legacyconnector.compat.jdk;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Legacy shader entry points. 1.7.10 mods write GLSL for the fixed-function pipeline (gl_Vertex, gl_ModelViewMatrix)
 * which the modern core profile cannot compile, and set shaders up on loading threads that have no OpenGL context,
 * where a driver call would abort the JVM. Shaders are therefore virtual: creation hands out ids that never reach the
 * driver and compile/link report success, so mods carry on. {@link LegacyPrograms} keeps what they set up and, on the render thread,
 * translates a bound program to the core profile and draws with it ({@code LegacyProgramDraw}).
 */
public final class GlCompat {
    private static final AtomicInteger NEXT = new AtomicInteger(0x20000000);
    private static final int COMPILE_STATUS = 35713, LINK_STATUS = 35714, VALIDATE_STATUS = 35715, OBJECT_COMPILE_STATUS_ARB = 35725;

    private GlCompat() {}

    public static int glCreateShader(int type) {
        return LegacyPrograms.createShader(type);
    }

    public static void glShaderSource(int shader, ByteBuffer source) {
        LegacyPrograms.shaderSource(shader, source);
    }

    public static void glShaderSource(int shader, CharSequence source) {
        LegacyPrograms.shaderSource(shader, source);
    }

    public static void glCompileShader(int shader) {
    }

    public static int glGetShader(int shader, int pname) {
        return pname == OBJECT_COMPILE_STATUS_ARB ? 1 : LegacyPrograms.query(shader, pname);
    }

    public static int glGetShaderi(int shader, int pname) {
        return glGetShader(shader, pname);
    }

    public static int glGetProgrami(int program, int pname) {
        return glGetShader(program, pname);
    }

    public static void glGetShaderiv(int shader, int pname, java.nio.IntBuffer out) {
        out.put(out.position(), glGetShader(shader, pname));
    }

    public static void glGetProgramiv(int program, int pname, java.nio.IntBuffer out) {
        out.put(out.position(), glGetShader(program, pname));
    }

    /** LWJGL 2's {@code glGetActiveUniform(program, index, maxLength)}: shaders are never compiled here, so no uniform has a name. */
    public static String glGetActiveUniform(int program, int index, int maxLength) {
        return "";
    }

    /** The LWJGL 2 form that returns size and type in one buffer: the virtual program has no uniforms, the buffer keeps what the caller put in it. */
    public static String glGetActiveUniform(int program, int index, int maxLength, java.nio.IntBuffer sizeAndType) {
        return "";
    }

    public static String glGetShaderInfoLog(int shader, int maxLength) {
        return "";
    }

    public static int glCreateProgram() {
        return LegacyPrograms.createProgram();
    }

    public static void glAttachShader(int program, int shader) {
        LegacyPrograms.attach(program, shader);
    }

    public static void glLinkProgram(int program) {
        LegacyPrograms.link(program);
    }

    public static void glValidateProgram(int program) {
    }

    public static int glGetProgram(int program, int pname) {
        return glGetShader(program, pname);
    }

    public static String glGetProgramInfoLog(int program, int maxLength) {
        return LegacyPrograms.infoLog(program);
    }

    public static void glUseProgram(int program) {
        LegacyPrograms.use(program);
    }

    public static void glDeleteShader(int shader) {
        LegacyPrograms.deleteShader(shader);
    }

    public static void glDeleteProgram(int program) {
        LegacyPrograms.deleteProgram(program);
    }

    public static int glGetUniformLocation(int program, CharSequence name) {
        return LegacyPrograms.uniformLocation(program, name);
    }

    public static void glBindAttribLocation(int program, int index, CharSequence name) {
    }

    // ARB_shader_objects spellings of the same calls.
    public static int glCreateShaderObjectARB(int type) {
        return glCreateShader(type);
    }

    public static void glShaderSourceARB(int shader, ByteBuffer source) {
        LegacyPrograms.shaderSource(shader, source);
    }

    public static void glShaderSourceARB(int shader, CharSequence source) {
        LegacyPrograms.shaderSource(shader, source);
    }

    public static void glCompileShaderARB(int shader) {
    }

    public static int glGetObjectParameteriARB(int object, int pname) {
        return glGetShader(object, pname);
    }

    public static String glGetInfoLogARB(int object, int maxLength) {
        return LegacyPrograms.infoLog(object);
    }

    public static int glCreateProgramObjectARB() {
        return glCreateProgram();
    }

    public static void glAttachObjectARB(int program, int shader) {
        LegacyPrograms.attach(program, shader);
    }

    public static void glLinkProgramARB(int program) {
        LegacyPrograms.link(program);
    }

    public static void glValidateProgramARB(int program) {
    }

    public static void glUseProgramObjectARB(int program) {
        LegacyPrograms.use(program);
    }

    public static void glDeleteObjectARB(int object) {
        LegacyPrograms.deleteObject(object);
    }

    public static int glGetUniformLocationARB(int program, CharSequence name) {
        return LegacyPrograms.uniformLocation(program, name);
    }

    // The rest of what mods call around shaders (OpenMods, CoFH, Mystcraft): virtual too, and never a driver call from a loading thread.
    public static void glDetachShader(int program, int shader) {
        LegacyPrograms.detach(program, shader);
    }

    public static void glDetachObjectARB(int program, int shader) {
        LegacyPrograms.detach(program, shader);
    }

    public static void glEnableVertexAttribArray(int index) {
    }

    public static void glDisableVertexAttribArray(int index) {
    }

    public static void glEnableVertexAttribArrayARB(int index) {
    }

    public static void glDisableVertexAttribArrayARB(int index) {
    }

    public static int glGetAttribLocation(int program, CharSequence name) {
        return -1;
    }

    public static int glGetAttribLocationARB(int program, CharSequence name) {
        return -1;
    }

    public static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset) {
    }

    public static void glVertexAttribPointerARB(int index, int size, int type, boolean normalized, int stride, long offset) {
    }

    public static void glVertexAttrib4fARB(int index, float x, float y, float z, float w) {
    }

    public static void glVertexAttribDivisor(int index, int divisor) {
    }

    public static void glDrawArraysInstanced(int mode, int first, int count, int primcount) {
    }

    /** EXT_framebuffer_object: the status check of a framebuffer that was never created reads as complete. */
    public static int glCheckFramebufferStatusEXT(int target) {
        return 36053;
    }

    public static int glGenVertexArraysARB() {
        return NEXT.getAndIncrement();
    }

    public static void glBindVertexArrayARB(int array) {
    }

    public static void glGenQueriesARB(java.nio.IntBuffer ids) {
        for (int i = ids.position(); i < ids.limit(); i++) ids.put(i, NEXT.getAndIncrement());
    }

    public static void glDeleteQueriesARB(java.nio.IntBuffer ids) {
    }

    // Reads of shader state (LibrarianLib, bbs, fluxloading): the shaders are virtual, so the buffers keep what the caller put in them
    // (zeros from a fresh buffer) and a virtual program has no active uniform of a size or type.
    public static int glGetActiveUniformSize(int program, int index) {
        return 1;
    }

    public static int glGetActiveUniformType(int program, int index) {
        return 0x1406; // GL_FLOAT
    }

    public static void glGetUniformf(int program, int location, java.nio.FloatBuffer out) {
    }

    public static void glGetUniformi(int program, int location, java.nio.IntBuffer out) {
    }

    public static void glGetVertexAttribf(int index, int pname, java.nio.FloatBuffer out) {
    }

    public static void glGetVertexAttribi(int index, int pname, java.nio.IntBuffer out) {
    }

    public static void glVertexAttribPointerBuffer(int index, int size, boolean normalized, int stride, java.nio.FloatBuffer data) {
    }

    // Uniform uploads: kept on the bound legacy program and set on its real program when it draws (LegacyPrograms.bind).
    public static void glUniform1fARB(int a0, float a1) {
        LegacyPrograms.uniform(a0, new float[] {a1}, 1);
    }

    public static void glUniform1f(int a0, float a1) {
        LegacyPrograms.uniform(a0, new float[] {a1}, 1);
    }

    public static void glUniform1iARB(int a0, int a1) {
        LegacyPrograms.uniform(a0, new int[] {a1}, 1);
    }

    public static void glUniform1i(int a0, int a1) {
        LegacyPrograms.uniform(a0, new int[] {a1}, 1);
    }

    public static void glUniform1ARBvf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 1);
    }

    public static void glUniform1vf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 1);
    }

    public static void glUniform1ARBvi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 1);
    }

    public static void glUniform1vi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 1);
    }

    public static void glUniform2fARB(int a0, float a1, float a2) {
        LegacyPrograms.uniform(a0, new float[] {a1, a2}, 2);
    }

    public static void glUniform2f(int a0, float a1, float a2) {
        LegacyPrograms.uniform(a0, new float[] {a1, a2}, 2);
    }

    public static void glUniform2iARB(int a0, int a1, int a2) {
        LegacyPrograms.uniform(a0, new int[] {a1, a2}, 2);
    }

    public static void glUniform2i(int a0, int a1, int a2) {
        LegacyPrograms.uniform(a0, new int[] {a1, a2}, 2);
    }

    public static void glUniform2ARBvf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 2);
    }

    public static void glUniform2vf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 2);
    }

    public static void glUniform2ARBvi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 2);
    }

    public static void glUniform2vi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 2);
    }

    public static void glUniform3fARB(int a0, float a1, float a2, float a3) {
        LegacyPrograms.uniform(a0, new float[] {a1, a2, a3}, 3);
    }

    public static void glUniform3f(int a0, float a1, float a2, float a3) {
        LegacyPrograms.uniform(a0, new float[] {a1, a2, a3}, 3);
    }

    public static void glUniform3iARB(int a0, int a1, int a2, int a3) {
        LegacyPrograms.uniform(a0, new int[] {a1, a2, a3}, 3);
    }

    public static void glUniform3i(int a0, int a1, int a2, int a3) {
        LegacyPrograms.uniform(a0, new int[] {a1, a2, a3}, 3);
    }

    public static void glUniform3ARBvf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 3);
    }

    public static void glUniform3vf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 3);
    }

    public static void glUniform3ARBvi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 3);
    }

    public static void glUniform3vi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 3);
    }

    public static void glUniform4fARB(int a0, float a1, float a2, float a3, float a4) {
        LegacyPrograms.uniform(a0, new float[] {a1, a2, a3, a4}, 4);
    }

    public static void glUniform4f(int a0, float a1, float a2, float a3, float a4) {
        LegacyPrograms.uniform(a0, new float[] {a1, a2, a3, a4}, 4);
    }

    public static void glUniform4iARB(int a0, int a1, int a2, int a3, int a4) {
        LegacyPrograms.uniform(a0, new int[] {a1, a2, a3, a4}, 4);
    }

    public static void glUniform4i(int a0, int a1, int a2, int a3, int a4) {
        LegacyPrograms.uniform(a0, new int[] {a1, a2, a3, a4}, 4);
    }

    public static void glUniform4ARBvf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 4);
    }

    public static void glUniform4vf(int a0, java.nio.FloatBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.floats(a1), 4);
    }

    public static void glUniform4ARBvi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 4);
    }

    public static void glUniform4vi(int a0, java.nio.IntBuffer a1) {
        LegacyPrograms.uniform(a0, LegacyPrograms.ints(a1), 4);
    }

    public static void glUniformMatrix2ARB(int a0, boolean a1, java.nio.FloatBuffer a2) {
        LegacyPrograms.uniformMatrix(a0, a1, a2, 2);
    }

    public static void glUniformMatrix2(int a0, boolean a1, java.nio.FloatBuffer a2) {
        LegacyPrograms.uniformMatrix(a0, a1, a2, 2);
    }

    public static void glUniformMatrix3ARB(int a0, boolean a1, java.nio.FloatBuffer a2) {
        LegacyPrograms.uniformMatrix(a0, a1, a2, 3);
    }

    public static void glUniformMatrix3(int a0, boolean a1, java.nio.FloatBuffer a2) {
        LegacyPrograms.uniformMatrix(a0, a1, a2, 3);
    }

    public static void glUniformMatrix4ARB(int a0, boolean a1, java.nio.FloatBuffer a2) {
        LegacyPrograms.uniformMatrix(a0, a1, a2, 4);
    }

    public static void glUniformMatrix4(int a0, boolean a1, java.nio.FloatBuffer a2) {
        LegacyPrograms.uniformMatrix(a0, a1, a2, 4);
    }

    /** LWJGL 2's Util.translateGLErrorString: the name of a GL error code. */
    public static String translateGLErrorString(int error) {
        return switch (error) {
            case 0 -> "No error";
            case 0x0500 -> "Invalid enum";
            case 0x0501 -> "Invalid value";
            case 0x0502 -> "Invalid operation";
            case 0x0503 -> "Stack overflow";
            case 0x0504 -> "Stack underflow";
            case 0x0505 -> "Out of memory";
            case 0x0506 -> "Invalid framebuffer operation";
            default -> null;
        };
    }

    /**
     * LWJGL 2's Util.checkGLError threw an OpenGLException on a pending GL error. The core profile reports errors the legacy code's
     * emulated calls never cause in 1.7.10, so the error is read (and cleared) but not thrown.
     */
    public static void checkGLError() {
        if (com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) org.lwjgl.opengl.GL11C.glGetError();
    }
}
