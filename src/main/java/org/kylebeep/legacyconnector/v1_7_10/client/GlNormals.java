package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix3d;
import org.joml.Vector3d;

/**
 * The light fixed-function GL gave a surface under a matrix that is not scaled alike in all directions. Mods flatten a slot icon onto a block's face with a
 * scale of 1.0E-5 across it: GL turned the normals by the inverse of that matrix, which makes them all but perpendicular to the face and very long, shortened
 * them by one factor for all ({@code GL_RESCALE_NORMAL}) or not at all, and lit them as long as they then were. The game's own drawing cuts such normals off
 * at a length of one in each direction by itself, which turns them elsewhere.
 */
final class GlNormals {
    /** From a normal as it reaches the buffer back to the model's own; and from there to GL's, with its length. */
    private final Matrix3d back, gl;
    private final SlotLight.Lights lights;

    private GlNormals(Matrix3d back, Matrix3d gl, SlotLight.Lights lights) {
        this.back = back;
        this.gl = gl;
        this.lights = lights;
    }

    /** Null when the pose scales alike in all directions: its normals are right as they are. */
    static GlNormals of(PoseStack.Pose pose, SlotLight.Lights lights, boolean rescale) {
        if (!stretched(pose)) return null;
        Matrix3d gl = new Matrix3d(pose.pose()), back = new Matrix3d(pose.normal());
        if (Math.abs(gl.determinant()) < 1.0E-30 || Math.abs(back.determinant()) < 1.0E-30) return null;
        gl.invert().transpose();
        // GL_RESCALE_NORMAL: one over the length of the third row of the inverse model-view matrix
        if (rescale) gl.scale(1.0 / gl.getColumn(2, new Vector3d()).length());
        return new GlNormals(back.invert(), gl, lights);
    }

    static boolean stretched(PoseStack.Pose pose) {
        Matrix3d m = new Matrix3d(pose.pose());
        double x = m.getColumn(0, new Vector3d()).length(), y = m.getColumn(1, new Vector3d()).length(), z = m.getColumn(2, new Vector3d()).length();
        // a flattened matrix that was turned afterwards has columns of about the same length, but they no longer stand at right angles
        double skew = Math.abs(m.getColumn(0, new Vector3d()).dot(m.getColumn(1, new Vector3d()))) + Math.abs(m.getColumn(1, new Vector3d()).dot(m.getColumn(2, new Vector3d())));
        double most = Math.max(x, Math.max(y, z)), least = Math.min(x, Math.min(y, z));
        return most > least * 1.01 || skew > 0.01 * most * most;
    }

    /** The brightness for a normal as it reaches the buffer, whatever its length is there. */
    float brightness(float x, float y, float z) {
        Vector3d n = back.transform(new Vector3d(x, y, z));
        if (!(n.length() > 0.0) || !n.isFinite()) return 1.0F;
        gl.transform(n.normalize());
        return SlotLight.brightness(lights.a(), lights.b(), (float) n.x, (float) n.y, (float) n.z);
    }
}
