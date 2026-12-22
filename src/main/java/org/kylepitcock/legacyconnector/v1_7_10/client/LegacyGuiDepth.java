package org.kylepitcock.legacyconnector.v1_7_10.client;

import org.joml.Matrix4f;

/**
 * The depth the HUD and the screens sit at. Up to 1.12.2 their model-view was moved to z -2000 under an orthographic projection from 1000 to 3000;
 * now it is about -11000 under one that reaches further. Legacy code that replaces the projection in there (a minimap drawing its map into a
 * framebuffer) sets the old range again for the rest of its drawing, which clips everything at the modern depth.
 */
final class LegacyGuiDepth {
    static final float OLD_DEPTH = -2000.0F;

    private LegacyGuiDepth() {}

    /** The move along z that brings the origin of {@code modelView} (the modern base with the pose on it) to the old depth. */
    static float shift(Matrix4f modelView) {
        return OLD_DEPTH - modelView.m32();
    }

    /** Takes the modern base model-view and the move to the old depth out of {@code pose} again. */
    static Matrix4f unfold(Matrix4f pose, Matrix4f base, float shift) {
        return pose.translateLocal(0, 0, -shift).mulLocal(new Matrix4f(base).invert());
    }
}
