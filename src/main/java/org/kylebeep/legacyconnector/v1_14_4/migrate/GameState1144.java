package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import org.joml.Matrix4f;

/**
 * What a batch of the game is drawn with and no render type sets: the model-view, the fog and the shader colour. A 1.14.4 renderer changes them for its own
 * drawing ({@code GlStateManager.disableFog()} before a beam); what the game had put into its buffers before is drawn as it was then.
 */
record GameState1144(Matrix4f modelView, float fogStart, float fogEnd, FogShape fogShape, float[] fogColor, float[] color) {
    static GameState1144 now() {
        return new GameState1144(new Matrix4f(RenderSystem.getModelViewMatrix()), RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd(),
                RenderSystem.getShaderFogShape(), RenderSystem.getShaderFogColor().clone(), RenderSystem.getShaderColor().clone());
    }

    boolean isNow() {
        return modelView.equals(RenderSystem.getModelViewMatrix()) && fogStart == RenderSystem.getShaderFogStart() && fogEnd == RenderSystem.getShaderFogEnd()
                && fogShape == RenderSystem.getShaderFogShape() && Arrays.equals(fogColor, RenderSystem.getShaderFogColor())
                && Arrays.equals(color, RenderSystem.getShaderColor());
    }

    /** Runs {@code draw} with this state and puts back what was set before. */
    void run(Runnable draw) {
        GameState1144 mod = now();
        RenderSystem.getModelViewStack().pushMatrix().set(modelView);
        RenderSystem.applyModelViewMatrix();
        set();
        try {
            draw.run();
        } finally {
            RenderSystem.getModelViewStack().popMatrix();
            RenderSystem.applyModelViewMatrix();
            mod.set();
        }
    }

    private void set() {
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
        RenderSystem.setShaderFogShape(fogShape);
        RenderSystem.setShaderFogColor(fogColor[0], fogColor[1], fogColor[2], fogColor[3]);
        RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
    }
}
