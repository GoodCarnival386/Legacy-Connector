package org.kylebeep.legacyconnector.v1_7_10.client;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * Texture coordinates given with one, three or four components, or per texture unit. Geometry is drawn with two: a missing t is 0, r is what no 2D texture
 * reads, and q divides the others. Where q differs between the corners of a face, the face is drawn as a grid (RenderContext.quad): GL divided at every pixel.
 */
public final class TexCoords {
    private TexCoords() {}

    public static void set(double s, double t, double q) {
        if (q == 0 || q == 1) {
            GL11.glTexCoord2d(s, t);
            return;
        }
        if (DisplayLists.recording() && DisplayLists.record(() -> set(s, t, q))) return;
        RenderContext.immediate().uv(s / q, t / q, q);
    }

    /**
     * {@code glMultiTexCoord}. Unit 0 has the texture's coordinates, unit 1 the lightmap's (1.7.10's own setLightmapTextureCoords was this call); the
     * layer draws with no further unit.
     */
    public static void set(int unit, double s, double t, double q) {
        if (unit == OpenGlHelper.defaultTexUnit) set(s, t, q);
        else if (unit == OpenGlHelper.lightmapTexUnit) light(q == 0 ? s : s / q, q == 0 ? t : t / q);
    }

    private static void light(double block, double sky) {
        if (DisplayLists.recording() && DisplayLists.record(() -> light(block, sky))) return;
        // between glBegin and glEnd it is the next corners' light, else the light of what is drawn from here on
        if (RenderContext.immediate().isDrawing()) RenderContext.arrayLight((float) block, (float) sky);
        else OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) block, (float) sky);
    }
}
